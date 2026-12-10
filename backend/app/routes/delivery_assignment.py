"""
Delivery Assignment Routes — Automatic driver assignment endpoint (Delivery 9).
Mounted at /api in main.py -> POST /api/delivery/{order_id}/auto-assign.
"""

from __future__ import annotations

from fastapi import APIRouter, Depends

from app.auth import require_vendor
from app.services.assignment_service import AssignmentService

router = APIRouter(prefix="/delivery", tags=["Delivery Assignment"])


def get_assignment_service() -> AssignmentService:
    return AssignmentService()


@router.post(
    "/{order_id}/auto-assign",
    summary="Automatically assign nearest available driver",
    description=(
        "Offers the delivery request to the nearest available driver (or longest-waiting "
        "online driver when fresh locations are unavailable) and advances on timeout. "
        "Requires a valid Firebase ID token belonging to the owning VENDOR."
    ),
)
async def auto_assign_driver(
    order_id: str,
    user: dict = Depends(require_vendor),
    service: AssignmentService = Depends(get_assignment_service),
) -> dict:
    return service.start_auto_assign(order_id=order_id, vendor_uid=user["uid"])
