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
 * A simplified pricing strategy that applies a single flat rate per hour for
 * every vehicle type, ignoring any configured slabs.
 *
 * <p>The total billable hours equals the stay duration rounded up to the nearest
 * whole hour (ceiling). If the stay duration is within the grace period the
 * charge is zero.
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

        if (totalMinutes <= gracePeriodMinutes) {
            return new PricingBreakdown(Collections.<SlabLine>emptyList(), BigDecimal.ZERO);
        }

        // Ceiling division: any partial hour counts as a full billable hour.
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
