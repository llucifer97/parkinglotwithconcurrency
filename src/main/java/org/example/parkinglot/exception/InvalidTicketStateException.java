package org.example.parkinglot.exception;

import org.example.parkinglot.model.TicketStatus;

/**
 * Thrown when an operation is attempted on a ticket whose current status
 * does not match the expected status required by that operation.
 */
public class InvalidTicketStateException extends RuntimeException {

    private final String ticketId;
    private final TicketStatus expectedStatus;

    public InvalidTicketStateException(String ticketId, TicketStatus expectedStatus) {
        super("Ticket " + ticketId + " is not in expected status: " + expectedStatus);
        this.ticketId = ticketId;
        this.expectedStatus = expectedStatus;
    }

    public String getTicketId() {
        return ticketId;
    }

    public TicketStatus getExpectedStatus() {
        return expectedStatus;
    }
}
