"""
Pytest suite for Delivery 9 automatic driver assignment and Firebase ID token auth.
"""

from __future__ import annotations

import copy
import os
import sys
from datetime import datetime, timedelta, timezone
from typing import Any
from unittest.mock import AsyncMock, patch

import pytest
from fastapi.testclient import TestClient

# Ensure backend root is importable
BACKEND_DIR = os.path.dirname(os.path.dirname(os.path.dirname(__file__)))
if BACKEND_DIR not in sys.path:
    sys.path.insert(0, BACKEND_DIR)

from app.config import Settings
from app.main import app
from app.routes.delivery_assignment import get_assignment_service
from app.services.assignment_service import AssignmentService


class FakeDeliveryRepository:
    """In-memory fake of DeliveryRepository supporting transactional updates."""

    def __init__(self) -> None:
        self.orders: dict[str, dict[str, Any]] = {}
        self.requests: dict[str, dict[str, Any]] = {}
        self.drivers: dict[str, dict[str, Any]] = {}
        self.presence: dict[str, dict[str, Any]] = {}
        self.locations: dict[str, dict[str, Any]] = {}
        self.notifications: dict[str, dict[str, Any]] = {}

    def get_order(self, order_id: str) -> dict[str, Any] | None:
        doc = self.orders.get(order_id)
        return copy.deepcopy(doc) if doc is not None else None

    def get_request(self, order_id: str) -> dict[str, Any] | None:
        doc = self.requests.get(order_id)
        return copy.deepcopy(doc) if doc is not None else None

    def list_offered_requests(self) -> list[dict[str, Any]]:
        return [
            copy.deepcopy(req)
            for req in self.requests.values()
            if req.get("status") == "OFFERED"
        ]

    def list_online_available_presence(self) -> list[dict[str, Any]]:
        return [
            copy.deepcopy(p)
            for p in self.presence.values()
            if p.get("isOnline") and p.get("isAvailable")
        ]

    def get_driver_profile(self, uid: str) -> dict[str, Any] | None:
        doc = self.drivers.get(uid)
        return copy.deepcopy(doc) if doc is not None else None

    def get_driver_location(self, uid: str) -> dict[str, Any] | None:
        doc = self.locations.get(uid)
        return copy.deepcopy(doc) if doc is not None else None

    def run_request_transaction(self, order_id: str, callback) -> Any:
        current = copy.deepcopy(self.requests.get(order_id))
        updates = callback(current)
        if updates and order_id in self.requests:
            self.requests[order_id].update(copy.deepcopy(updates))
        return updates

    def save_vendor_no_driver_notification(self, order_id: str, vendor_id: str) -> None:
        notif_id = f"NO_DRIVER_ANSWERED_{order_id}_{vendor_id}"
        self.notifications[notif_id] = {
            "id": notif_id,
            "userId": vendor_id,
            "relatedOrderId": order_id,
            "route": f"vendor_order_detail/{order_id}",
        }


def _make_settings(**overrides) -> Settings:
    defaults = dict(
        offer_timeout_seconds=45,
        max_assignment_attempts=5,
        max_location_age_seconds=120,
        assignment_deadline_seconds=300,
    )
    defaults.update(overrides)
    return Settings(**defaults)


def _seed_base_order(repo: FakeDeliveryRepository, now: datetime, order_id: str = "ord-1", vendor_id: str = "vendor-1"):
    repo.orders[order_id] = {"orderId": order_id, "vendorId": vendor_id, "orderStatus": "READY"}
    repo.requests[order_id] = {
        "orderId": order_id,
        "vendorId": vendor_id,
        "pickupLocation": {"latitude": 9.0300, "longitude": 38.7400},
        "status": "OPEN",
        "declinedBy": [],
    }


def _add_driver(
    repo: FakeDeliveryRepository,
    uid: str,
    now: datetime,
    *,
    online: bool = True,
    available: bool = True,
    current_order: str | None = None,
    verified: str = "APPROVED",
    lat: float | None = 9.0310,
    lon: float | None = 38.7410,
    loc_age_sec: int = 10,
    presence_age_sec: int = 60,
):
    repo.drivers[uid] = {"uid": uid, "verificationStatus": verified}
    repo.presence[uid] = {
        "uid": uid,
        "isOnline": online,
        "isAvailable": available,
        "currentOrderId": current_order,
        "updatedAt": now - timedelta(seconds=presence_age_sec),
    }
    if lat is not None and lon is not None:
        repo.locations[uid] = {
            "uid": uid,
            "location": {"latitude": lat, "longitude": lon},
            "updatedAt": now - timedelta(seconds=loc_age_sec),
        }


def test_ranks_by_distance_and_skips_ineligible_drivers():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now)
    repo.requests["ord-1"]["declinedBy"] = ["drv-declined"]

    # Ineligible drivers closer than drv-near:
    _add_driver(repo, "drv-declined", now, lat=9.0301, lon=38.7401)
    _add_driver(repo, "drv-stale", now, lat=9.0301, lon=38.7401, loc_age_sec=300)
    _add_driver(repo, "drv-busy", now, available=False, current_order="ord-x", lat=9.0301, lon=38.7401)
    _add_driver(repo, "drv-offline", now, online=False, lat=9.0301, lon=38.7401)
    _add_driver(repo, "drv-unapproved", now, verified="PENDING", lat=9.0301, lon=38.7401)

    # Eligible drivers: drv-near is closer than drv-far
    _add_driver(repo, "drv-far", now, lat=9.0800, lon=38.7900, loc_age_sec=15)
    _add_driver(repo, "drv-near", now, lat=9.0320, lon=38.7420, loc_age_sec=15)

    service = AssignmentService(repo, _make_settings(), clock=lambda: now)
    result = service.start_auto_assign("ord-1", "vendor-1")

    assert result["status"] == "OFFERED"
    assert result["offeredToDriverId"] == "drv-near"
    assert result["rankingMode"] == "haversine"
    assert repo.requests["ord-1"]["status"] == "OFFERED"
    assert repo.requests["ord-1"]["offeredToDriverId"] == "drv-near"


def test_fallback_to_longest_waiting_when_no_fresh_locations():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now)

    _add_driver(repo, "drv-newer", now, lat=None, lon=None, presence_age_sec=30)
    _add_driver(repo, "drv-oldest", now, lat=None, lon=None, presence_age_sec=600)

    service = AssignmentService(repo, _make_settings(), clock=lambda: now)
    result = service.start_auto_assign("ord-1", "vendor-1")

    assert result["status"] == "OFFERED"
    assert result["offeredToDriverId"] == "drv-oldest"
    assert result["rankingMode"] == "longest_waiting"


def test_timeout_moves_offer_to_next_driver():
    current_time = [datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)]
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, current_time[0])
    _add_driver(repo, "drv-A", current_time[0], lat=9.0310, lon=38.7410, loc_age_sec=5)
    _add_driver(repo, "drv-B", current_time[0], lat=9.0400, lon=38.7500, loc_age_sec=5)

    service = AssignmentService(repo, _make_settings(offer_timeout_seconds=45), clock=lambda: current_time[0])
    first = service.start_auto_assign("ord-1", "vendor-1")
    assert first["offeredToDriverId"] == "drv-A"

    # Advance clock past timeout (locations refreshed for drv-B)
    current_time[0] += timedelta(seconds=50)
    repo.locations["drv-B"]["updatedAt"] = current_time[0] - timedelta(seconds=5)

    scanned = service.scan_expired_offers()
    assert len(scanned) == 1
    assert scanned[0]["action"] == "reoffered"
    assert scanned[0]["offeredToDriverId"] == "drv-B"
    assert "drv-A" in repo.requests["ord-1"]["declinedBy"]
    assert repo.requests["ord-1"]["assignmentAttempts"] == 2


def test_no_candidates_leaves_request_open_and_notifies_vendor():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now)

    service = AssignmentService(repo, _make_settings(), clock=lambda: now)
    result = service.start_auto_assign("ord-1", "vendor-1")

    assert result["status"] == "OPEN"
    assert result["action"] == "no_candidates"
    assert repo.requests["ord-1"]["status"] == "OPEN"
    assert repo.requests["ord-1"]["offeredToDriverId"] is None
    assert "NO_DRIVER_ANSWERED_ord-1_vendor-1" in repo.notifications


def test_attempt_limit_stops_assignment_and_sets_open():
    current_time = [datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)]
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, current_time[0])
    _add_driver(repo, "drv-1", current_time[0], lat=9.0310, lon=38.7410)
    _add_driver(repo, "drv-2", current_time[0], lat=9.0320, lon=38.7420)
    _add_driver(repo, "drv-3", current_time[0], lat=9.0330, lon=38.7430)

    service = AssignmentService(
        repo,
        _make_settings(offer_timeout_seconds=30, max_assignment_attempts=2, assignment_deadline_seconds=300),
        clock=lambda: current_time[0],
    )
    assert service.start_auto_assign("ord-1", "vendor-1")["offeredToDriverId"] == "drv-1"

    current_time[0] += timedelta(seconds=35)
    repo.locations["drv-2"]["updatedAt"] = current_time[0]
    assert service.process_expired_offer("ord-1")["offeredToDriverId"] == "drv-2"

    # Attempt 2 expires -> max_assignment_attempts=2 reached -> stop & revert to OPEN
    current_time[0] += timedelta(seconds=35)
    repo.locations["drv-3"]["updatedAt"] = current_time[0]
    stopped = service.process_expired_offer("ord-1")
    assert stopped["action"] == "stopped_limit_or_deadline"
    assert repo.requests["ord-1"]["status"] == "OPEN"
    assert repo.requests["ord-1"]["offeredToDriverId"] is None
    assert "NO_DRIVER_ANSWERED_ord-1_vendor-1" in repo.notifications


def test_overall_deadline_stops_assignment_and_sets_open():
    current_time = [datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)]
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, current_time[0])
    _add_driver(repo, "drv-1", current_time[0], lat=9.0310, lon=38.7410)
    _add_driver(repo, "drv-2", current_time[0], lat=9.0320, lon=38.7420)

    service = AssignmentService(
        repo,
        _make_settings(offer_timeout_seconds=45, max_assignment_attempts=5, assignment_deadline_seconds=60),
        clock=lambda: current_time[0],
    )
    assert service.start_auto_assign("ord-1", "vendor-1")["offeredToDriverId"] == "drv-1"

    current_time[0] += timedelta(seconds=70)
    repo.locations["drv-2"]["updatedAt"] = current_time[0]
    stopped = service.process_expired_offer("ord-1")
    assert stopped["action"] == "stopped_limit_or_deadline"
    assert repo.requests["ord-1"]["status"] == "OPEN"
    assert "NO_DRIVER_ANSWERED_ord-1_vendor-1" in repo.notifications


def test_double_call_is_idempotent():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now)
    _add_driver(repo, "drv-1", now, lat=9.0310, lon=38.7410)
    _add_driver(repo, "drv-2", now, lat=9.0320, lon=38.7420)

    service = AssignmentService(repo, _make_settings(), clock=lambda: now)
    first = service.start_auto_assign("ord-1", "vendor-1")
    second = service.start_auto_assign("ord-1", "vendor-1")

    assert first["action"] == "offered"
    assert first["offeredToDriverId"] == "drv-1"
    assert second["action"] == "already_offered"
    assert second["offeredToDriverId"] == "drv-1"
    assert repo.requests["ord-1"]["assignmentAttempts"] == 1


def test_accepted_request_is_never_overwritten():
    current_time = [datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)]
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, current_time[0])
    _add_driver(repo, "drv-1", current_time[0], lat=9.0310, lon=38.7410)
    _add_driver(repo, "drv-2", current_time[0], lat=9.0320, lon=38.7420)

    service = AssignmentService(repo, _make_settings(), clock=lambda: current_time[0])
    service.start_auto_assign("ord-1", "vendor-1")

    # Driver 1 accepts before timeout scan runs
    repo.requests["ord-1"]["status"] = "ACCEPTED"
    repo.requests["ord-1"]["driverId"] = "drv-1"
    repo.requests["ord-1"]["offeredToDriverId"] = None

    current_time[0] += timedelta(seconds=60)
    res_scan = service.process_expired_offer("ord-1")
    res_call = service.start_auto_assign("ord-1", "vendor-1")

    assert res_scan["action"] == "skipped_status_ACCEPTED"
    assert res_call["action"] == "already_terminal_or_assigned"
    assert repo.requests["ord-1"]["status"] == "ACCEPTED"
    assert repo.requests["ord-1"]["driverId"] == "drv-1"


def test_manual_offer_is_not_auto_reassigned_by_scanner():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now)
    # Manual Delivery 3 offer has no autoAssignEnabled flag
    repo.requests["ord-1"]["status"] = "OFFERED"
    repo.requests["ord-1"]["offeredToDriverId"] = "drv-manual"
    repo.requests["ord-1"]["expiresAt"] = now - timedelta(seconds=30)

    _add_driver(repo, "drv-other", now, lat=9.0310, lon=38.7410)

    service = AssignmentService(repo, _make_settings(), clock=lambda: now)
    results = service.scan_expired_offers()
    assert results == []
    assert repo.requests["ord-1"]["offeredToDriverId"] == "drv-manual"


def test_http_endpoint_auth_and_ownership():
    now = datetime(2026, 12, 10, 12, 0, 0, tzinfo=timezone.utc)
    repo = FakeDeliveryRepository()
    _seed_base_order(repo, now, order_id="ord-auth", vendor_id="vendor-owner")
    _add_driver(repo, "drv-1", now, lat=9.0310, lon=38.7410)
    service = AssignmentService(repo, _make_settings(), clock=lambda: now)

    app.dependency_overrides[get_assignment_service] = lambda: service
    try:
        client = TestClient(app)

        # 1. Missing token -> 401
        r_missing = client.post("/api/delivery/ord-auth/auto-assign")
        assert r_missing.status_code == 401

        # 2. Invalid token -> 401
        with patch("app.auth.firebase_auth.verify_id_token", side_effect=ValueError("bad token")):
            r_invalid = client.post(
                "/api/delivery/ord-auth/auto-assign",
                headers={"Authorization": "Bearer invalid-jwt"},
            )
        assert r_invalid.status_code == 401

        # 3. Non-vendor role -> 403
        with (
            patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "cust-1"}),
            patch("app.auth.get_document", new=AsyncMock(return_value={"role": "CUSTOMER"})),
        ):
            r_role = client.post(
                "/api/delivery/ord-auth/auto-assign",
                headers={"Authorization": "Bearer valid-customer-jwt"},
            )
        assert r_role.status_code == 403

        # 4. Wrong vendor owner -> 403
        with (
            patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "other-vendor"}),
            patch("app.auth.get_document", new=AsyncMock(return_value={"role": "VENDOR"})),
        ):
            r_owner = client.post(
                "/api/delivery/ord-auth/auto-assign",
                headers={"Authorization": "Bearer valid-other-vendor-jwt"},
            )
        assert r_owner.status_code == 403

        # 5. Owning vendor -> 200 and route is /api/delivery/... (not /api/api/...)
        with (
            patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "vendor-owner"}),
            patch("app.auth.get_document", new=AsyncMock(return_value={"role": "VENDOR"})),
        ):
            r_ok = client.post(
                "/api/delivery/ord-auth/auto-assign",
                headers={"Authorization": "Bearer valid-owner-jwt"},
            )
        assert r_ok.status_code == 200
        body = r_ok.json()
        assert body["status"] == "OFFERED"
        assert body["offeredToDriverId"] == "drv-1"
    finally:
        app.dependency_overrides.clear()
