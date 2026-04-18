package org.example.parkinglot.exception;

/**
 * Thrown when an entry is attempted for a vehicle that already has an active
 * or pending-payment ticket in the same building.
 */
public class DuplicateTicketException extends RuntimeException {

    private final String licensePlate;

    public DuplicateTicketException(String licensePlate) {
        super("Active ticket already exists for vehicle: " + licensePlate);
        this.licensePlate = licensePlate;
    }

    public String getLicensePlate() {
        return licensePlate;
    }
}
