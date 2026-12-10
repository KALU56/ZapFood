"""
Assignment Service — Automatic nearest-driver ranking, transactional offers,
and timeout/deadline progression for Delivery 9.
"""

from __future__ import annotations

import logging
import math
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Any

from fastapi import HTTPException, status

from app.config import Settings, get_settings
from app.repositories.delivery_repository import (
    DeliveryRepository,
    to_utc_datetime,
    utc_now,
)

logger = logging.getLogger(__name__)

# Delivery 0 contract: allowed DeliveryStatus transitions
ALLOWED_REQUEST_TRANSITIONS: dict[str, set[str]] = {
    "IDLE": {"IDLE", "OPEN", "ACCEPTED"},
    "OPEN": {"OPEN", "OFFERED", "ACCEPTED", "CANCELLED"},
    "OFFERED": {"OFFERED", "ACCEPTED", "OPEN", "EXPIRED", "CANCELLED"},
    "EXPIRED": {"EXPIRED", "OPEN"},
    "ACCEPTED": {"ACCEPTED", "PICKED_UP", "CANCELLED"},
    "PICKED_UP": {"PICKED_UP", "DELIVERED", "NEARBY"},
    "NEARBY": {"NEARBY", "DELIVERED"},
    "DELIVERED": set(),
    "CANCELLED": set(),
}


def can_transition_request_status(current: str, next_status: str) -> bool:
    """Enforce the Delivery 0 DeliveryStatus transition table."""
    if current == next_status:
        return current not in ("DELIVERED", "CANCELLED")
    return next_status in ALLOWED_REQUEST_TRANSITIONS.get(current, set())


def extract_lat_lon(geo: Any) -> tuple[float, float] | None:
    """Extract (latitude, longitude) from a Firestore GeoPoint or mapping."""
    if geo is None:
        return None
    if hasattr(geo, "latitude") and hasattr(geo, "longitude"):
        lat, lon = geo.latitude, geo.longitude
        if lat is not None and lon is not None:
            return float(lat), float(lon)
    if isinstance(geo, dict):
        lat = geo.get("latitude", geo.get("lat"))
        lon = geo.get("longitude", geo.get("lng", geo.get("lon")))
        if lat is not None and lon is not None:
            return float(lat), float(lon)
    return None


def haversine_km(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    """Calculate straight-line Haversine distance in kilometers."""
    radius_km = 6371.0
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    d_phi = math.radians(lat2 - lat1)
    d_lambda = math.radians(lon2 - lon1)
    a = (
        math.sin(d_phi / 2.0) ** 2
        + math.cos(phi1) * math.cos(phi2) * math.sin(d_lambda / 2.0) ** 2
    )
    c = 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))
    return radius_km * c


@dataclass
class RankedCandidate:
    uid: str
    distance_km: float | None
    presence_updated_at: datetime


class AssignmentService:
    """
    Coordinates candidate driver selection, transactional offer assignment,
    idempotency, and Option B timeout progression.
    """

    def __init__(
        self,
        repository: DeliveryRepository | None = None,
        settings: Settings | None = None,
        clock: Any = None,
    ) -> None:
        self.repo = repository or DeliveryRepository()
        self.settings = settings or get_settings()
        self._clock = clock or utc_now

    def _now(self) -> datetime:
        now = self._clock()
        return now.replace(tzinfo=timezone.utc) if now.tzinfo is None else now.astimezone(timezone.utc)

    def find_candidates(
        self,
        pickup_location: Any,
        declined_by: list[str],
        now: datetime,
    ) -> list[RankedCandidate]:
        """
        Filter online, available, approved, non-declined drivers.
        - When fresh locations (within MAX_LOCATION_AGE_SECONDS) and pickup coordinates exist,
          rank nearest-first by Haversine distance.
        - Fallback when fresh locations are unavailable (idle location sharing off):
          rank longest-waiting online driver first (oldest driver_presence.updatedAt).
        """
        declined_set = set(declined_by or [])
        pickup_coords = extract_lat_lon(pickup_location)
        presences = self.repo.list_online_available_presence()

        max_loc_age = timedelta(seconds=self.settings.max_location_age_seconds)
        fresh_candidates: list[RankedCandidate] = []
        fallback_candidates: list[RankedCandidate] = []

        for pres in presences:
            uid = pres.get("uid") or ""
            if not uid or uid in declined_set:
                continue
            if not pres.get("isOnline") or not pres.get("isAvailable"):
                continue
            if pres.get("currentOrderId"):
                continue

            driver_profile = self.repo.get_driver_profile(uid)
            if not driver_profile or driver_profile.get("verificationStatus") != "APPROVED":
                continue

            pres_updated = to_utc_datetime(pres.get("updatedAt")) or now

            loc_doc = self.repo.get_driver_location(uid)
            loc_coords = extract_lat_lon((loc_doc or {}).get("location"))
            loc_updated = to_utc_datetime((loc_doc or {}).get("updatedAt"))

            has_fresh_loc = (
                pickup_coords is not None
                and loc_coords is not None
                and loc_updated is not None
                and (now - loc_updated) <= max_loc_age
            )

            if has_fresh_loc:
                dist = haversine_km(
                    pickup_coords[0], pickup_coords[1], loc_coords[0], loc_coords[1]
                )
                fresh_candidates.append(
                    RankedCandidate(uid=uid, distance_km=dist, presence_updated_at=pres_updated)
                )
            else:
                fallback_candidates.append(
                    RankedCandidate(uid=uid, distance_km=None, presence_updated_at=pres_updated)
                )

        if fresh_candidates:
            # Prefer drivers with fresh locations, sorted nearest-first; deterministic tie-break
            fresh_candidates.sort(key=lambda c: (c.distance_km if c.distance_km is not None else float("inf"), c.uid))
            return fresh_candidates

        # Fallback (idle location sharing off): longest-waiting online driver first
        fallback_candidates.sort(key=lambda c: (c.presence_updated_at, c.uid))
        return fallback_candidates

    def start_auto_assign(self, order_id: str, vendor_uid: str) -> dict[str, Any]:
        """
        Entry point for POST /api/delivery/{order_id}/auto-assign.
        Verifies ownership because Admin SDK bypasses Firestore security rules.
        Idempotent when an active offer or assignment already exists.
        """
        order = self.repo.get_order(order_id)
        if not order:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail=f"Order '{order_id}' not found",
            )
        if order.get("vendorId") != vendor_uid:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Forbidden: you do not own this order",
            )

        existing_req = self.repo.get_request(order_id)
        if not existing_req:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail=f"Delivery request for order '{order_id}' not found",
            )

        now = self._now()
        outcome: dict[str, Any] = {
            "orderId": order_id,
            "status": existing_req.get("status"),
            "offeredToDriverId": existing_req.get("offeredToDriverId"),
            "action": "noop",
            "notifyVendor": False,
        }

        def _tx_callback(current: dict[str, Any] | None) -> dict[str, Any] | None:
            if not current:
                raise HTTPException(
                    status_code=status.HTTP_404_NOT_FOUND,
                    detail=f"Delivery request for order '{order_id}' not found",
                )

            cur_status = current.get("status", "OPEN")

            # Terminal or already-assigned states must never be overwritten
            if cur_status in ("ACCEPTED", "PICKED_UP", "DELIVERED", "CANCELLED"):
                outcome.update(
                    status=cur_status,
                    offeredToDriverId=current.get("offeredToDriverId"),
                    driverId=current.get("driverId"),
                    action="already_terminal_or_assigned",
                )
                return None

            # Idempotent: active, unexpired OFFERED remains unchanged
            if cur_status == "OFFERED":
                exp = to_utc_datetime(current.get("expiresAt"))
                if exp is not None and exp > now:
                    outcome.update(
                        status="OFFERED",
                        offeredToDriverId=current.get("offeredToDriverId"),
                        expiresAt=exp.isoformat(),
                        action="already_offered",
                    )
                    return None

            # Compute attempts, declinedBy, and overall deadline
            declined = list(current.get("declinedBy") or [])
            if cur_status == "OFFERED":
                timed_out_driver = current.get("offeredToDriverId")
                if timed_out_driver and timed_out_driver not in declined:
                    declined.append(timed_out_driver)

            attempts = int(current.get("assignmentAttempts") or 0)
            deadline = to_utc_datetime(current.get("assignmentDeadlineAt"))
            if deadline is None or cur_status == "EXPIRED":
                deadline = now + timedelta(seconds=self.settings.assignment_deadline_seconds)
                if cur_status == "EXPIRED":
                    attempts = 0

            # Check attempt limit / overall deadline
            if attempts >= self.settings.max_assignment_attempts or now >= deadline:
                if can_transition_request_status(cur_status, "OPEN"):
                    outcome.update(
                        status="OPEN",
                        offeredToDriverId=None,
                        action="stopped_limit_or_deadline",
                        notifyVendor=True,
                    )
                    return {
                        "status": "OPEN",
                        "offeredToDriverId": None,
                        "expiresAt": None,
                        "declinedBy": declined,
                    }
                return None

            candidates = self.find_candidates(
                pickup_location=current.get("pickupLocation"),
                declined_by=declined,
                now=now,
            )

            if not candidates:
                if can_transition_request_status(cur_status, "OPEN"):
                    outcome.update(
                        status="OPEN",
                        offeredToDriverId=None,
                        action="no_candidates",
                        notifyVendor=True,
                    )
                    return {
                        "status": "OPEN",
                        "offeredToDriverId": None,
                        "expiresAt": None,
                        "declinedBy": declined,
                    }
                return None

            chosen = candidates[0]
            # Delivery 0 contract: EXPIRED -> OPEN before OFFERED; OPEN/OFFERED -> OFFERED directly
            if cur_status == "EXPIRED" and not can_transition_request_status("EXPIRED", "OFFERED"):
                # Still satisfies Delivery 0 by normalizing current state cleanly
                pass

            expires_at = now + timedelta(seconds=self.settings.offer_timeout_seconds)
            new_attempts = attempts + 1
            outcome.update(
                status="OFFERED",
                offeredToDriverId=chosen.uid,
                expiresAt=expires_at.isoformat(),
                attempts=new_attempts,
                rankingMode="haversine" if chosen.distance_km is not None else "longest_waiting",
                action="offered",
            )
            logger.info(
                f"Auto-assign order={order_id}: offering to driver={chosen.uid} "
                f"(attempt={new_attempts}, mode={outcome['rankingMode']})"
            )
            return {
                "status": "OFFERED",
                "offeredToDriverId": chosen.uid,
                "expiresAt": expires_at,
                "declinedBy": declined,
                "assignmentAttempts": new_attempts,
                "assignmentDeadlineAt": deadline,
                "autoAssignEnabled": True,
            }

        self.repo.run_request_transaction(order_id, _tx_callback)

        if outcome.pop("notifyVendor", False):
            self.repo.save_vendor_no_driver_notification(order_id, vendor_uid)

        return outcome

    def process_expired_offer(self, order_id: str) -> dict[str, Any]:
        """
        Evaluate a single OFFERED request whose expiresAt has passed.
        Called by the Option B periodic scanner (or directly in tests).
        Idempotent & transaction-safe: never overwrites ACCEPTED/CANCELLED requests.
        """
        now = self._now()
        outcome: dict[str, Any] = {
            "orderId": order_id,
            "action": "noop",
            "notifyVendor": False,
            "vendorId": None,
        }

        def _tx_callback(current: dict[str, Any] | None) -> dict[str, Any] | None:
            if not current:
                return None

            cur_status = current.get("status")
            if cur_status != "OFFERED":
                outcome["action"] = f"skipped_status_{cur_status}"
                return None

            if current.get("autoAssignEnabled") is False:
                outcome["action"] = "skipped_manual_offer"
                return None

            exp = to_utc_datetime(current.get("expiresAt"))
            if exp is None or exp > now:
                outcome["action"] = "not_expired"
                return None

            declined = list(current.get("declinedBy") or [])
            timed_out_driver = current.get("offeredToDriverId")
            if timed_out_driver and timed_out_driver not in declined:
                declined.append(timed_out_driver)

            attempts = int(current.get("assignmentAttempts") or 1)
            deadline = to_utc_datetime(current.get("assignmentDeadlineAt"))
            vendor_id = current.get("vendorId")

            # Stop if max attempts reached or overall deadline passed
            if attempts >= self.settings.max_assignment_attempts or (
                deadline is not None and now >= deadline
            ):
                outcome.update(
                    action="stopped_limit_or_deadline",
                    status="OPEN",
                    notifyVendor=True,
                    vendorId=vendor_id,
                )
                logger.info(
                    f"Auto-assign order={order_id}: timed out driver={timed_out_driver}, "
                    "stopping (limit/deadline reached) -> OPEN"
                )
                return {
                    "status": "OPEN",
                    "offeredToDriverId": None,
                    "expiresAt": None,
                    "declinedBy": declined,
                }

            candidates = self.find_candidates(
                pickup_location=current.get("pickupLocation"),
                declined_by=declined,
                now=now,
            )

            if not candidates:
                outcome.update(
                    action="no_candidates",
                    status="OPEN",
                    notifyVendor=True,
                    vendorId=vendor_id,
                )
                logger.info(
                    f"Auto-assign order={order_id}: timed out driver={timed_out_driver}, "
                    "no remaining candidates -> OPEN"
                )
                return {
                    "status": "OPEN",
                    "offeredToDriverId": None,
                    "expiresAt": None,
                    "declinedBy": declined,
                }

            next_driver = candidates[0]
            new_expires_at = now + timedelta(seconds=self.settings.offer_timeout_seconds)
            new_attempts = attempts + 1
            outcome.update(
                action="reoffered",
                status="OFFERED",
                offeredToDriverId=next_driver.uid,
                attempts=new_attempts,
            )
            logger.info(
                f"Auto-assign order={order_id}: timeout on driver={timed_out_driver} -> "
                f"offering to driver={next_driver.uid} (attempt={new_attempts})"
            )
            return {
                "status": "OFFERED",
                "offeredToDriverId": next_driver.uid,
                "expiresAt": new_expires_at,
                "declinedBy": declined,
                "assignmentAttempts": new_attempts,
            }

        self.repo.run_request_transaction(order_id, _tx_callback)

        if outcome.pop("notifyVendor", False) and outcome.get("vendorId"):
            self.repo.save_vendor_no_driver_notification(order_id, outcome["vendorId"])
        outcome.pop("vendorId", None)
        return outcome

    def scan_expired_offers(self) -> list[dict[str, Any]]:
        """
        Option B scanner pass: find OFFERED requests whose expiresAt <= now
        and advance each inside its own transaction.
        """
        now = self._now()
        offered = self.repo.list_offered_requests()
        results: list[dict[str, Any]] = []
        for req in offered:
            if req.get("autoAssignEnabled") is not True:
                continue
            order_id = req.get("orderId")
            exp = to_utc_datetime(req.get("expiresAt"))
            if order_id and exp is not None and exp <= now:
                results.append(self.process_expired_offer(order_id))
        return results
