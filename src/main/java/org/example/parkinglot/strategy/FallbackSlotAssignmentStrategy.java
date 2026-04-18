package org.example.parkinglot.strategy;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Default {@link SlotAssignmentStrategy} implementation using an exact-fit-first,
 * fallback-to-larger-size compatibility model.
 *
 * <p><b>Design pattern — Strategy:</b> This class is the concrete strategy injected
 * into the lot at construction time. Replacing it with another implementation changes
 * the full assignment policy without touching any repository, service, or controller code.
 * It is therefore the primary extension point for slot-assignment rules.
 *
 * <p><b>Compatibility mapping (the pluggable policy):</b>
 * <ul>
 *   <li>MOTORCYCLE — [SMALL, MEDIUM, LARGE]: SMALL is always preferred; MEDIUM and LARGE
 *       are fallbacks when no SMALL slot is available, avoiding wasted capacity.</li>
 *   <li>CAR        — [MEDIUM, LARGE]: A CAR physically cannot fit in a SMALL slot.</li>
 *   <li>TRUCK      — [LARGE]: A TRUCK requires the largest size; no fallback exists.</li>
 * </ul>
 * The order of the list matters: the repository uses it to filter candidates and
 * {@link #selectSlot} uses the {@link SlotSize} ordinal to reassert exact-fit preference.
 *
 * <p><b>Selection semantics:</b> Within the compatible candidates, the slot with the
 * smallest {@link SlotSize} ordinal is chosen first (SMALL=0 &lt; MEDIUM=1 &lt; LARGE=2),
 * preventing unnecessary use of oversized slots. Ties on size are broken by label order,
 * which — assuming labels like "A1", "A2" — naturally maps to nearest-available-slot.
 */
public class FallbackSlotAssignmentStrategy implements SlotAssignmentStrategy {

    @Override
    public List<SlotSize> compatibleSizes(VehicleType vehicleType) {
        switch (vehicleType) {
            case MOTORCYCLE:
                return Arrays.asList(SlotSize.SMALL, SlotSize.MEDIUM, SlotSize.LARGE);
            case CAR:
                return Arrays.asList(SlotSize.MEDIUM, SlotSize.LARGE);
            case TRUCK:
                return Collections.singletonList(SlotSize.LARGE);
            default:
                throw new IllegalArgumentException("Unknown vehicle type: " + vehicleType);
        }
    }

    /**
     * Selects the best slot by preferring exact-fit sizes first (SMALL before MEDIUM
     * before LARGE), then by label within the same size for nearest-slot semantics.
     *
     * <p>The two-level sort is intentional:
     * <ol>
     *   <li>Primary key — {@code SlotSize.ordinal()} encodes size order (SMALL=0,
     *       MEDIUM=1, LARGE=2) so that a smaller slot is always preferred over a
     *       larger one, minimising wasted capacity when a vehicle could fit in
     *       multiple sizes.</li>
     *   <li>Secondary key — label string order gives deterministic, nearest-first
     *       behaviour for slots of equal size (assuming labels like "A1" &lt; "A2").</li>
     * </ol>
     */
    @Override
    public ParkingSlot selectSlot(List<ParkingSlot> availableSlots) {
        if (availableSlots == null || availableSlots.isEmpty()) {
            return null;
        }
        return availableSlots.stream()
                // Primary sort: ordinal ensures SMALL wins over MEDIUM wins over LARGE,
                // so we never assign an oversized slot when a correctly-sized one exists.
                .min(Comparator.comparingInt((ParkingSlot s) -> s.getSlotSize().ordinal())
                        // Secondary sort: label order breaks ties deterministically and maps
                        // to "nearest slot" when labels are assigned sequentially per floor.
                        .thenComparing(ParkingSlot::getLabel))
                .orElse(null);
    }
}
