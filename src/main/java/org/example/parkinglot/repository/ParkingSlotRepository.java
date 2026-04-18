package org.example.parkinglot.repository;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;

import java.util.List;

/**
 * Persistence contract for {@link ParkingSlot} entities.
 *
 * The occupySlot method models a compare-and-swap (CAS) update that mirrors
 * an optimistic-locking UPDATE ... WHERE version = ? at the database level,
 * enabling safe concurrent slot assignment without a distributed lock.
 */
public interface ParkingSlotRepository {

    /**
     * Returns all AVAILABLE slots in the given building whose size appears in
     * the provided list. Results are ordered by floor then label ascending so
     * that callers receive the "nearest" slots first without additional sorting.
     *
     * @param buildingId the building to search within
     * @param sizes      the acceptable slot sizes (non-null, non-empty)
     * @return ordered list of matching available slots; empty if none found
     */
    List<ParkingSlot> findAvailableByBuildingAndSizes(String buildingId, List<SlotSize> sizes);

    /**
     * Attempts to mark the slot as OCCUPIED using optimistic locking.
     * The update succeeds only when the slot's current version equals
     * {@code expectedVersion} AND its status is AVAILABLE. On success the
     * version is incremented by one.
     *
     * @param slotId          the slot to occupy
     * @param expectedVersion the version the caller read when selecting the slot
     * @return {@code true} if the slot was successfully occupied; {@code false}
     *         if the version has changed or the slot is no longer available
     */
    boolean occupySlot(String slotId, long expectedVersion);

    /**
     * Returns the slot to AVAILABLE status unconditionally.
     * Called when a vehicle exits and the payment is confirmed.
     *
     * @param slotId the slot to release
     */
    void freeSlot(String slotId);
}
