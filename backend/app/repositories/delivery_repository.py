"""
Delivery Repository — Firestore persistence & transactional state transitions
for automatic driver assignment (Delivery 9).
"""

from __future__ import annotations

import logging
import time
from datetime import datetime, timezone
from typing import Any, Callable

from firebase_admin import firestore as fb_firestore

from app.services.firebase_client import get_firestore_client

logger = logging.getLogger(__name__)


def utc_now() -> datetime:
    """Return current timezone-aware UTC datetime."""
    return datetime.now(timezone.utc)


def to_utc_datetime(value: Any) -> datetime | None:
    """Normalize Firestore Timestamp, datetime, or epoch seconds/ms to UTC datetime."""
    if value is None:
        return None
    if isinstance(value, datetime):
        if value.tzinfo is None:
            return value.replace(tzinfo=timezone.utc)
        return value.astimezone(timezone.utc)
    if hasattr(value, "to_datetime"):
        dt = value.to_datetime()
        return dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt.astimezone(timezone.utc)
    if isinstance(value, (int, float)):
        ts = value / 1000.0 if value > 1e12 else float(value)
        return datetime.fromtimestamp(ts, tz=timezone.utc)
    return None


class DeliveryRepository:
    """
    Encapsulates Firestore reads and transactional updates for Delivery 9.
    """

    COLLECTION_ORDERS = "orders"
    COLLECTION_REQUESTS = "delivery_requests"
    COLLECTION_DRIVERS = "drivers"
    COLLECTION_PRESENCE = "driver_presence"
    COLLECTION_LOCATIONS = "driver_locations"
    COLLECTION_NOTIFICATIONS = "notifications"

    def _db(self):
        return get_firestore_client()

    def get_order(self, order_id: str) -> dict[str, Any] | None:
        doc = self._db().collection(self.COLLECTION_ORDERS).document(order_id).get()
        if doc.exists:
            data = doc.to_dict() or {}
            data.setdefault("orderId", doc.id)
            return data
        return None

    def get_request(self, order_id: str) -> dict[str, Any] | None:
        doc = self._db().collection(self.COLLECTION_REQUESTS).document(order_id).get()
        if doc.exists:
            data = doc.to_dict() or {}
            data.setdefault("orderId", doc.id)
            return data
        return None

    def list_offered_requests(self) -> list[dict[str, Any]]:
        docs = (
            self._db()
            .collection(self.COLLECTION_REQUESTS)
            .where("status", "==", "OFFERED")
            .get()
        )
        results: list[dict[str, Any]] = []
        for doc in docs:
            if doc.exists:
                data = doc.to_dict() or {}
                data.setdefault("orderId", doc.id)
                results.append(data)
        return results

    def list_online_available_presence(self) -> list[dict[str, Any]]:
        docs = (
            self._db()
            .collection(self.COLLECTION_PRESENCE)
            .where("isOnline", "==", True)
            .where("isAvailable", "==", True)
            .get()
        )
        results: list[dict[str, Any]] = []
        for doc in docs:
            if doc.exists:
                data = doc.to_dict() or {}
                data.setdefault("uid", doc.id)
                results.append(data)
        return results

    def get_driver_profile(self, uid: str) -> dict[str, Any] | None:
        doc = self._db().collection(self.COLLECTION_DRIVERS).document(uid).get()
        if doc.exists:
            data = doc.to_dict() or {}
            data.setdefault("uid", doc.id)
            return data
        return None

    def get_driver_location(self, uid: str) -> dict[str, Any] | None:
        doc = self._db().collection(self.COLLECTION_LOCATIONS).document(uid).get()
        if doc.exists:
            data = doc.to_dict() or {}
            data.setdefault("uid", doc.id)
            return data
        return None

    def run_request_transaction(
        self,
        order_id: str,
        callback: Callable[[dict[str, Any] | None], dict[str, Any] | None],
    ) -> Any:
        """
        Atomically read delivery_requests/{order_id} inside a Firestore transaction,
        pass its snapshot dict to [callback], and apply the returned update dict (if any).
        """
        db = self._db()
        req_ref = db.collection(self.COLLECTION_REQUESTS).document(order_id)
        transaction = db.transaction()

        @fb_firestore.transactional
        def _in_tx(tx):
            snap = req_ref.get(transaction=tx)
            current = (snap.to_dict() or {}) if snap.exists else None
            if current is not None:
                current.setdefault("orderId", snap.id)
            updates = callback(current)
            if updates:
                tx.update(req_ref, updates)
            return updates

        return _in_tx(transaction)

    def save_vendor_no_driver_notification(self, order_id: str, vendor_id: str) -> None:
        """
        Write a deterministic Delivery 8 notification to notifications/{NO_DRIVER_ANSWERED_...}
        so retries overwrite cleanly without creating duplicates.
        """
        if not order_id or not vendor_id:
            return
        short_id = order_id[-6:].upper()
        notif_id = f"NO_DRIVER_ANSWERED_{order_id}_{vendor_id}"
        payload = {
            "id": notif_id,
            "userId": vendor_id,
            "title": "No Driver Accepted",
            "message": f"No driver accepted order #{short_id} yet. Try again.",
            "type": "ORDER_STATUS_UPDATE",
            "status": "UNREAD",
            "createdAt": int(time.time() * 1000),
            "isRead": False,
            "relatedOrderId": order_id,
            "readAt": None,
            "route": f"vendor_order_detail/{order_id}",
        }
        try:
            self._db().collection(self.COLLECTION_NOTIFICATIONS).document(notif_id).set(payload)
        except Exception as exc:
            logger.warning(f"Failed to persist no-driver notification for {order_id}: {exc}")
