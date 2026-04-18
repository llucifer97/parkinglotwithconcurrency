package org.example.parkinglot.strategy;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;

import java.util.List;

/**
 * Defines how a vehicle is matched to an available parking slot.
 *
 * Implementations control two orthogonal concerns:
 *   1. Which slot sizes are physically compatible with a given vehicle type.
 *   2. Which single slot should be chosen from the compatible candidates.
 */
public interface SlotAssignmentStrategy {

    /**
     * Returns the slot sizes that the given vehicle type can fit in,
     * ordered by preference — exact-fit size first, then progressively
     * larger fallback sizes.
     *
     * @param vehicleType the type of vehicle seeking a slot
     * @return ordered list of compatible {@link SlotSize} values (never null, never empty)
     */
    List<SlotSize> compatibleSizes(VehicleType vehicleType);

    /**
     * Selects the best slot from a pre-filtered list of available candidates.
     * The caller is responsible for supplying only slots whose size is already
     * in {@link #compatibleSizes(VehicleType)} and whose status is AVAILABLE.
     *
     * @param availableSlots candidate slots (non-null; may be empty)
     * @return the chosen slot, or {@code null} if the list is empty
     */
    ParkingSlot selectSlot(List<ParkingSlot> availableSlots);
}
