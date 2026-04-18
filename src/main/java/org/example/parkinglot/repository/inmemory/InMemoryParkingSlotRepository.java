package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.SlotStatus;
import org.example.parkinglot.repository.ParkingSlotRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory implementation of {@link ParkingSlotRepository} backed by a
 * {@link ConcurrentHashMap}. Optimistic locking in {@link #occupySlot} is
 * enforced with a {@code synchronized} block on the individual slot object,
 * which simulates a database-level CAS UPDATE ... WHERE version = ?.
 */
public class InMemoryParkingSlotRepository implements ParkingSlotRepository {

    private final ConcurrentHashMap<String, ParkingSlot> slots = new ConcurrentHashMap<>();

    /**
     * Seeds the repository with a slot. Intended for test/demo setup only.
     *
     * @param slot the slot to add
     */
    public void addSlot(ParkingSlot slot) {
        slots.put(slot.getId(), slot);
    }

    @Override
    public List<ParkingSlot> findAvailableByBuildingAndSizes(String buildingId, List<SlotSize> sizes) {
        return slots.values().stream()
                .filter(slot -> buildingId.equals(slot.getBuildingId()))
                .filter(slot -> SlotStatus.AVAILABLE.equals(slot.getStatus()))
                .filter(slot -> sizes.contains(slot.getSlotSize()))
                .sorted(Comparator.comparing(ParkingSlot::getFloorId)
                        .thenComparing(ParkingSlot::getLabel))
                .collect(Collectors.toList());
    }

    /**
     * Attempts to mark the slot OCCUPIED using optimistic locking.
     * The {@code synchronized} block on the slot instance ensures that two
     * concurrent threads cannot both observe the same version and both succeed.
     *
     * @param slotId          the slot to occupy
     * @param expectedVersion the version the caller read before selecting this slot
     * @return {@code true} if the CAS succeeded; {@code false} otherwise
     */
    @Override
    public boolean occupySlot(String slotId, long expectedVersion) {
        ParkingSlot slot = slots.get(slotId);
        if (slot == null) {
            return false;
        }
        synchronized (slot) {
            if (slot.getVersion() != expectedVersion || !SlotStatus.AVAILABLE.equals(slot.getStatus())) {
                return false;
            }
            slot.setStatus(SlotStatus.OCCUPIED);
            slot.setVersion(slot.getVersion() + 1);
            return true;
        }
    }

    @Override
    public void freeSlot(String slotId) {
        ParkingSlot slot = slots.get(slotId);
        if (slot != null) {
            synchronized (slot) {
                slot.setStatus(SlotStatus.AVAILABLE);
            }
        }
    }
}
