package org.example.parkinglot.exception;

import org.example.parkinglot.model.VehicleType;

/**
 * Thrown when no available slot exists for the requested vehicle type.
 */
public class LotFullException extends RuntimeException {

    private final VehicleType vehicleType;

    public LotFullException(VehicleType vehicleType) {
        super("No available slot for vehicle type: " + vehicleType);
        this.vehicleType = vehicleType;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }
}
