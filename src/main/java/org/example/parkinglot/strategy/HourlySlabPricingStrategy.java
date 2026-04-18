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
 * Concrete {@link PricingStrategy} that computes parking fees using an ordered list
 * of hourly rate slabs, where each slab covers a specific duration window.
 *
 * <p><b>Design pattern — Strategy:</b> This is one interchangeable pricing algorithm.
 * Swap it for {@link FlatRatePricingStrategy} (or any other implementation) at lot
 * construction time to change pricing system-wide. No calling code needs to change.
 *
 * <p><b>Algorithm (all arithmetic is done in minutes to avoid floating-point drift):</b>
 * <ol>
 *   <li>Compute total duration in minutes. If it is within the grace period, return a
 *       zero-charge breakdown immediately — the customer pays nothing.</li>
 *   <li>Sort slabs by {@code fromHour} ascending (defensive copy; the caller should
 *       already supply them sorted, but sorting here makes the strategy self-contained).</li>
 *   <li>Walk each slab and calculate how many whole or partial hours of the stay fall
 *       within {@code [fromHour*60, toHour*60)}. The last slab (toHour == null) is
 *       open-ended and absorbs all remaining time, no matter how long the stay.</li>
 *   <li>Partial hours within each slab are rounded up (ceiling) independently before
 *       multiplying by that slab's rate. Rounding per-slab rather than on the total
 *       means a 61-minute stay spanning two slabs may round up in both slabs.</li>
 *   <li>Each slab that contributes at least one billable minute produces a
 *       {@link SlabLine}; slabs not reached by the stay are silently skipped.</li>
 * </ol>
 */
public class HourlySlabPricingStrategy implements PricingStrategy {

    @Override
    public PricingBreakdown calculate(VehicleType vehicleType, Instant entryTime,
                                      Instant exitTime, List<PricingSlab> slabs,
                                      int gracePeriodMinutes) {

        // Minute precision avoids floating-point drift when slicing stays across slab boundaries.
        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();

        // Grace period check: a short stop (e.g. immediate exit after entry mistake) is free.
        if (totalMinutes <= gracePeriodMinutes) {
            return new PricingBreakdown(Collections.<SlabLine>emptyList(), BigDecimal.ZERO);
        }

        // Work in exact minutes to preserve fractional-hour boundaries per slab.
        // Each slab boundary is expressed in whole hours → convert to minutes for comparison.
        // Sorting here makes this strategy self-contained even if the caller passes
        // an unsorted list, without mutating the caller's collection.
        List<PricingSlab> ordered = slabs.stream()
                .sorted(Comparator.comparingInt(PricingSlab::getFromHour))
                .collect(Collectors.toList());

        List<SlabLine> lines = new ArrayList<SlabLine>();
        BigDecimal total = BigDecimal.ZERO;

        for (PricingSlab slab : ordered) {
            // Convert the slab's hour boundary to minutes so all comparisons stay in the
            // same unit throughout the loop body.
            long slabStartMinutes = (long) slab.getFromHour() * 60L;

            // If the stay hasn't reached this slab's start, nothing to charge here.
            // Because slabs are sorted, no subsequent slab can apply either — but we
            // continue rather than break so future slabs with unusual fromHour values
            // (e.g. non-contiguous gaps) are still evaluated correctly.
            if (totalMinutes <= slabStartMinutes) {
                continue;
            }

            // A null toHour marks the last (open-ended) slab that absorbs all remaining
            // time, no matter how long the vehicle stays. Long.MAX_VALUE is safe here
            // because minutesInSlab is capped by Math.min with the finite totalMinutes.
            long slabEndMinutes = slab.getToHour() != null
                    ? (long) slab.getToHour() * 60L
                    : Long.MAX_VALUE;

            // Clamp the stay to the slab's window: we only bill for the portion of
            // the stay that falls within [slabStart, slabEnd), not the entire stay.
            long minutesInSlab = Math.min(totalMinutes, slabEndMinutes) - slabStartMinutes;

            if (minutesInSlab <= 0) {
                continue;
            }

            // Ceiling division: round any partial hour up to a full billable hour.
            // Rounding is applied per slab independently, so a 61-minute stay spanning
            // two slabs can incur a rounding surcharge in each slab separately.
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
