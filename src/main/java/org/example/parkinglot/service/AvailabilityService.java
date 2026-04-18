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
 * Read-only query service that surfaces current slot availability for a building.
 *
 * <p><b>Architectural role:</b> Availability is a read-heavy, latency-sensitive concern — UIs
 * and kiosk displays poll it frequently. Isolating it in its own service makes it easy to
 * add a caching layer without touching any write-path code.
 *
 * <p><b>Caching note:</b> In production this service would sit behind a short-TTL cache
 * (e.g. Caffeine in-process or Redis for multi-instance deployments, ~2 s TTL). Slot-state
 * changes written by EntryService and PaymentService would either invalidate the cache entry
 * or publish an event that refreshes it. That design keeps read traffic off the primary
 * database while still converging to the true count within a few seconds. For this
 * in-memory simulation the repository is queried directly, which is equivalent.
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
        // Fetch across all sizes in one repository call to avoid N round-trips per size enum value.
        List<SlotSize> allSizes = Arrays.asList(SlotSize.values());
        List<ParkingSlot> available = slotRepository.findAvailableByBuildingAndSizes(buildingId, allSizes);

        // Group in-memory rather than issuing a COUNT-per-size query; at typical lot scales
        // (hundreds of slots) this is cheaper than the extra query overhead, and it works
        // identically whether the repository is a database or an in-memory map.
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
