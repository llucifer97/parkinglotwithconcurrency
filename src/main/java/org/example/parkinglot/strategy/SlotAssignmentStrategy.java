package org.example.parkinglot.strategy;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;

import java.util.List;

/**
 * Strategy pattern contract for slot assignment.
 *
 * <p>This interface is the single extension point for slot-assignment policy.
 * Swapping the implementation injected into the lot changes the entire
 * vehicle-to-slot matching behaviour without touching any other class.
 *
 * <p>Implementations control two orthogonal concerns:
 *   1. <b>Compatibility</b> — which slot sizes are physically usable by a given vehicle type.
 *      Returning more than one size enables the "fallback" behaviour where a smaller
 *      vehicle accepts a larger slot when its preferred size is full.
 *   2. <b>Selection</b> — given the already-filtered candidate list, which single slot
 *      to assign. This is where policies such as "nearest slot", "least-recently-used",
 *      or "lowest floor first" live.
 *
 * <p>To add a new assignment policy (e.g. VIP-reserved slots, EV-priority lanes),
 * implement this interface and wire the new class into the lot at construction time.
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
