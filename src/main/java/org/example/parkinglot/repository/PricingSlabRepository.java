package org.example.parkinglot.repository;

import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.VehicleType;

import java.util.List;

/**
 * Persistence contract for {@link PricingSlab} entities.
 */
public interface PricingSlabRepository {

    /**
     * Returns all pricing slabs configured for the given building and vehicle type,
     * sorted by {@code fromHour} ascending so callers can process them in order.
     *
     * @param buildingId  the building whose pricing configuration is needed
     * @param vehicleType the vehicle type to price
     * @return ordered list of slabs; empty if none are configured
     */
    List<PricingSlab> findByBuildingAndVehicleType(String buildingId, VehicleType vehicleType);
}
