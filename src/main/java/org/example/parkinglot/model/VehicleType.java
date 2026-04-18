package org.example.parkinglot.model;

/**
 * Classifies vehicles that can enter the parking lot.
 *
 * <p>VehicleType drives two orthogonal concerns:
 * <ol>
 *   <li><b>Slot compatibility</b> — {@link org.example.parkinglot.strategy.SlotAssignmentStrategy#compatibleSizes}
 *       maps each type to the set of {@link SlotSize} values it may occupy
 *       (e.g. a MOTORCYCLE may use SMALL, MEDIUM, or LARGE; a TRUCK is LARGE only).</li>
 *   <li><b>Pricing</b> — {@link org.example.parkinglot.repository.PricingSlabRepository#findByBuildingAndVehicleType}
 *       retrieves rate slabs specific to each vehicle category.</li>
 * </ol>
 */
public enum VehicleType {
    MOTORCYCLE,
    CAR,
    TRUCK
}
