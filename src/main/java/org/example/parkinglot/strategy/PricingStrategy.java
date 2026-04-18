package org.example.parkinglot.strategy;

import org.example.parkinglot.model.PricingBreakdown;
import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.VehicleType;

import java.time.Instant;
import java.util.List;

/**
 * Defines how a parking fee is computed for a completed stay.
 *
 * Implementations may use slab-based rates, flat rates, or any other
 * pricing model. They must honour the grace period: if the stay duration
 * is within the grace window the charge must be zero.
 */
public interface PricingStrategy {

    /**
     * Calculates the parking fee for a single stay.
     *
     * @param vehicleType        the type of vehicle (may influence rate tiers)
     * @param entryTime          the moment the vehicle entered the lot
     * @param exitTime           the moment the vehicle exited the lot
     * @param slabs              the ordered list of pricing slabs configured for the lot
     *                           (sorted by {@code fromHour} ascending); may be empty for
     *                           flat-rate implementations that ignore slabs
     * @param gracePeriodMinutes free-exit window in minutes; stays at or under this
     *                           duration incur no charge
     * @return a {@link PricingBreakdown} containing per-slab line items and the total;
     *         never null
     */
    PricingBreakdown calculate(VehicleType vehicleType, Instant entryTime, Instant exitTime,
                               List<PricingSlab> slabs, int gracePeriodMinutes);
}
