package org.example.parkinglot.strategy;

import org.example.parkinglot.model.PricingBreakdown;
import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.SlabLine;
import org.example.parkinglot.model.VehicleType;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Computes parking fees using an ordered list of hourly rate slabs.
 *
 * <p>Algorithm:
 * <ol>
 *   <li>Compute total duration in minutes. If it is within the grace period, return a
 *       zero-charge breakdown immediately.</li>
 *   <li>Sort slabs by {@code fromHour} ascending (defensive copy; the caller should
 *       already supply them sorted).</li>
 *   <li>Walk each slab and calculate how many whole or partial hours of the stay fall
 *       within {@code [fromHour, toHour)}. The last slab (toHour == null) is open-ended
 *       and absorbs all remaining hours.</li>
 *   <li>Partial hours within a slab are rounded up (ceiling) before multiplying by
 *       the slab rate.</li>
 *   <li>Each contributing slab produces one {@link SlabLine}; slabs with zero hours
 *       are omitted from the breakdown.</li>
 * </ol>
 */
public class HourlySlabPricingStrategy implements PricingStrategy {

    @Override
    public PricingBreakdown calculate(VehicleType vehicleType, Instant entryTime,
                                      Instant exitTime, List<PricingSlab> slabs,
                                      int gracePeriodMinutes) {

        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();

        if (totalMinutes <= gracePeriodMinutes) {
            return new PricingBreakdown(Collections.<SlabLine>emptyList(), BigDecimal.ZERO);
        }

        // Work in exact minutes to preserve fractional-hour boundaries per slab.
        // Each slab boundary is expressed in whole hours → convert to minutes for comparison.
        List<PricingSlab> ordered = slabs.stream()
                .sorted(Comparator.comparingInt(PricingSlab::getFromHour))
                .collect(Collectors.toList());

        List<SlabLine> lines = new ArrayList<SlabLine>();
        BigDecimal total = BigDecimal.ZERO;

        for (PricingSlab slab : ordered) {
            long slabStartMinutes = (long) slab.getFromHour() * 60L;

            // If the stay hasn't reached this slab's start, nothing to charge here.
            if (totalMinutes <= slabStartMinutes) {
                continue;
            }

            long slabEndMinutes = slab.getToHour() != null
                    ? (long) slab.getToHour() * 60L
                    : Long.MAX_VALUE;

            // Minutes of the stay that fall within [slabStart, slabEnd).
            long minutesInSlab = Math.min(totalMinutes, slabEndMinutes) - slabStartMinutes;

            if (minutesInSlab <= 0) {
                continue;
            }

            // Ceiling division: round any partial hour up to a full billable hour.
            long billableHours = (minutesInSlab + 59L) / 60L;

            BigDecimal slabCharge = slab.getRatePerHour()
                    .multiply(BigDecimal.valueOf(billableHours));

            String slabLabel = buildSlabLabel(slab, billableHours);
            lines.add(new SlabLine(slabLabel, slabCharge));
            total = total.add(slabCharge);
        }

        return new PricingBreakdown(lines, total);
    }

    /**
     * Produces a human-readable label describing the slab range and hours billed,
     * e.g. "Hour 0-2 (2 hrs @ 50.00/hr)" or "Hour 3+ (1 hr @ 80.00/hr)".
     */
    private String buildSlabLabel(PricingSlab slab, long billableHours) {
        String range = slab.getToHour() != null
                ? "Hour " + slab.getFromHour() + "-" + slab.getToHour()
                : "Hour " + slab.getFromHour() + "+";
        String hrWord = billableHours == 1 ? "hr" : "hrs";
        return range + " (" + billableHours + " " + hrWord
                + " @ " + slab.getRatePerHour().toPlainString() + "/hr)";
    }
}
