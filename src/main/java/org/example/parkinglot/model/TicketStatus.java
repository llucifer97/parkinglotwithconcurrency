package org.example.parkinglot.model;

/**
 * State machine for a {@link ParkingTicket} throughout a vehicle's parking session.
 *
 * <p>Valid transitions (enforced by the service layer):
 * <pre>
 *   ACTIVE  ──(exit requested)──►  PENDING_PAYMENT
 *                                        │
 *                              (payment confirmed)
 *                                        │
 *                                        ▼
 *                                      PAID  ──(gate released)──►  EXITED
 * </pre>
 *
 * <p>Only ACTIVE and PENDING_PAYMENT are treated as "in-session" by
 * {@link org.example.parkinglot.repository.ParkingTicketRepository#findActiveByBuildingAndPlate},
 * which is why a vehicle cannot enter twice while its ticket is still in either of
 * those states. PAID and EXITED are terminal from a billing perspective.
 */
public enum TicketStatus {
    // Vehicle is currently parked; fee accumulation has started.
    ACTIVE,
    // Vehicle has requested exit; fee has been calculated but payment not yet confirmed.
    PENDING_PAYMENT,
    // Payment confirmed by the gateway; gate may be released.
    PAID,
    // Vehicle has physically left; ticket is fully closed.
    EXITED
}
