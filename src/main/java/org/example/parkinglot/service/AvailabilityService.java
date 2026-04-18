package org.example.parkinglot.service;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;
import org.example.parkinglot.repository.ParkingSlotRepository;
import org.example.parkinglot.strategy.SlotAssignmentStrategy;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Provides slot availability information for a building.
 *
 * In production these reads would typically be served from a cache (e.g. Redis)
 * that is updated by slot-state-change events. Here they query the repository
 * directly, which is acceptable for the in-memory simulation.
 */
public class AvailabilityService {

    private final ParkingSlotRepository slotRepository;

    public AvailabilityService(ParkingSlotRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    /**
     * Returns the count of available slots grouped by {@link SlotSize}.
     * Sizes with zero available slots are omitted from the result map.
     *
     * @param buildingId the building to query
     * @return map of slot size to available count
     */
    public Map<SlotSize, Long> getAvailability(String buildingId) {
        List<SlotSize> allSizes = Arrays.asList(SlotSize.values());
        List<ParkingSlot> available = slotRepository.findAvailableByBuildingAndSizes(buildingId, allSizes);

        return available.stream()
                .collect(Collectors.groupingBy(ParkingSlot::getSlotSize, Collectors.counting()));
    }

    /**
     * Returns the total number of slots a given vehicle type can use in the building.
     * This counts all available slots whose size appears in the vehicle type's
     * compatible-sizes list as defined by the strategy.
     *
     * @param buildingId the building to query
     * @param vehicleType the vehicle type to check compatibility for
     * @param strategy the assignment strategy that defines compatible sizes
     * @return total number of slots the vehicle type can park in
     */
    public long getCompatibleAvailability(String buildingId, VehicleType vehicleType,
                                          SlotAssignmentStrategy strategy) {
        List<SlotSize> compatibleSizes = strategy.compatibleSizes(vehicleType);
        List<ParkingSlot> available = slotRepository.findAvailableByBuildingAndSizes(buildingId, compatibleSizes);
        return available.size();
    }
}
