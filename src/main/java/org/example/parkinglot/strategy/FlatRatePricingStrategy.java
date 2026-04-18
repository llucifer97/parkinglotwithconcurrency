package org.example.parkinglot.strategy;

import org.example.parkinglot.model.PricingBreakdown;
import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.SlabLine;
import org.example.parkinglot.model.VehicleType;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

/**
 * Concrete {@link PricingStrategy} that applies a single flat rate per hour for
 * every vehicle type, ignoring any configured slabs.
 *
 * <p><b>Design pattern — Strategy:</b> This class demonstrates how the Strategy pattern
 * makes pricing models interchangeable. Replacing {@link HourlySlabPricingStrategy}
 * with this class at lot construction time switches the entire lot to flat-rate billing
 * without any change to checkout, service, or controller code.
 * It is also the simplest possible implementation to verify that the pattern wiring
 * (injection, interface contract, grace-period invariant) works correctly.
 *
 * <p>The total billable hours equals the stay duration rounded up to the nearest
 * whole hour (ceiling). The {@code slabs} parameter from the interface is intentionally
 * ignored — this strategy's rate is fixed at construction time and applies uniformly
 * regardless of how long the vehicle stays. If the stay duration is within the grace
 * period the charge is zero, honouring the interface contract.
 */
public class FlatRatePricingStrategy implements PricingStrategy {

    private final BigDecimal ratePerHour;

    /**
     * @param ratePerHour the fixed rate charged per billable hour (must not be null)
     */
    public FlatRatePricingStrategy(BigDecimal ratePerHour) {
        if (ratePerHour == null) {
            throw new IllegalArgumentException("ratePerHour must not be null");
        }
        this.ratePerHour = ratePerHour;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The {@code slabs} parameter is intentionally ignored; this strategy uses
     * the single {@code ratePerHour} supplied at construction time.
     */
    @Override
    public PricingBreakdown calculate(VehicleType vehicleType, Instant entryTime,
                                      Instant exitTime, List<PricingSlab> slabs,
                                      int gracePeriodMinutes) {

        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();

        // Grace period: a stay shorter than or equal to the threshold exits for free.
        // Using <= rather than < means a stay of exactly gracePeriodMinutes is also free,
        // matching operator intent (e.g. "first 15 minutes free" includes the 15th minute).
        if (totalMinutes <= gracePeriodMinutes) {
            return new PricingBreakdown(Collections.<SlabLine>emptyList(), BigDecimal.ZERO);
        }

        // Ceiling division: any partial hour counts as a full billable hour.
        // e.g. 61 minutes → 2 billable hours (not 1), consistent with industry norms
        // and with the per-slab rounding in HourlySlabPricingStrategy.
        long billableHours = (totalMinutes + 59L) / 60L;

        BigDecimal total = ratePerHour.multiply(BigDecimal.valueOf(billableHours));

        String hrWord = billableHours == 1 ? "hr" : "hrs";
        String label = "Flat rate ("
                + billableHours + " " + hrWord
                + " @ " + ratePerHour.toPlainString() + "/hr)";

        List<SlabLine> lines = Collections.singletonList(new SlabLine(label, total));
        return new PricingBreakdown(lines, total);
    }
}
