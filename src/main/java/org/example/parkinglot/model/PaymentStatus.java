package org.example.parkinglot.model;

/**
 * Outcome states of a single {@link Payment} attempt.
 *
 * <p>A payment record is written with status PENDING before the gateway is called.
 * This write-before-call pattern ensures that if the process crashes mid-flight
 * the incomplete attempt is visible and can be reconciled. The gateway's response
 * then drives the status to SUCCESS or FAILED.
 *
 * <p>Only a SUCCESS outcome causes the corresponding {@link ParkingTicket} status
 * to advance to PAID and the slot to be released.
 */
public enum PaymentStatus {
    SUCCESS,
    FAILED,
    // Intermediate state: record persisted, gateway call in-flight or not yet made.
    PENDING
}
