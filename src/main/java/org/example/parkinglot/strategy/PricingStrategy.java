package org.example.parkinglot.strategy;

import org.example.parkinglot.model.PricingBreakdown;
import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.VehicleType;

import java.time.Instant;
import java.util.List;

/**
 * Strategy pattern contract for fee calculation.
 *
 * <p>This interface is the single extension point for pricing logic.
 * Injecting a different implementation into the lot changes how fees are
 * computed lot-wide without modifying the checkout or ticketing code.
 *
 * <p>All implementations share two invariants:
 * <ul>
 *   <li>A stay that falls within the grace period must produce a zero-charge
 *       {@link org.example.parkinglot.model.PricingBreakdown}.</li>
 *   <li>The returned breakdown must never be null; an empty line list with
 *       {@code BigDecimal.ZERO} total is the correct representation of a free exit.</li>
 * </ul>
 *
 * <p>To add a new pricing model (e.g. per-minute billing, daily caps, loyalty discounts),
 * implement this interface and inject the new class into the lot at construction time.
 * Existing implementations may be used as a reference for the grace-period and
 * ceiling-rounding conventions.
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
