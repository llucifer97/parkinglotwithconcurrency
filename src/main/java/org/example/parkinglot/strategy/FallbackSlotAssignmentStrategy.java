package org.example.parkinglot.strategy;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Default slot-assignment strategy that uses exact-fit-first compatibility
 * and picks the first slot from the candidate list.
 *
 * <p>Compatibility rules:
 * <ul>
 *   <li>MOTORCYCLE — SMALL, MEDIUM, LARGE (exact fit first, then larger fallbacks)</li>
 *   <li>CAR        — MEDIUM, LARGE</li>
 *   <li>TRUCK      — LARGE</li>
 * </ul>
 *
 * <p>Slot selection relies on the repository supplying candidates already sorted
 * by floor ascending then label ascending, giving "nearest available slot" semantics
 * without any extra sorting here.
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
     */
    @Override
    public ParkingSlot selectSlot(List<ParkingSlot> availableSlots) {
        if (availableSlots == null || availableSlots.isEmpty()) {
            return null;
        }
        return availableSlots.stream()
                .min(Comparator.comparingInt((ParkingSlot s) -> s.getSlotSize().ordinal())
                        .thenComparing(ParkingSlot::getLabel))
                .orElse(null);
    }
}
