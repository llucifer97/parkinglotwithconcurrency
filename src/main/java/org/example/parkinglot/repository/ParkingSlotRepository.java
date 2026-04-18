package org.example.parkinglot.repository;

import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.SlotSize;

import java.util.List;

/**
 * Persistence contract for {@link ParkingSlot} entities.
 *
 * <p><b>Architectural role:</b> This interface is the sole authority for reading and
 * mutating slot state. All concurrency safety for slot assignment is expressed through
 * the {@link #occupySlot} CAS contract — service-layer code must never modify a slot's
 * status or version by any other means.
 *
 * <p>{@link #occupySlot} models the SQL pattern:
 * <pre>
 *   UPDATE parking_slot
 *   SET    status = 'OCCUPIED', version = version + 1
 *   WHERE  id = :slotId
 *     AND  version = :expectedVersion
 *     AND  status  = 'AVAILABLE'
 * </pre>
 * Returning {@code false} (rowCount = 0) signals the caller to discard its stale
 * candidate and retry with a fresh read, which is exactly what
 * {@link org.example.parkinglot.service.EntryService} does in its CAS loop.
 */
public interface ParkingSlotRepository {

    /**
     * Returns all AVAILABLE slots in the given building whose size appears in
     * the provided list. Results are ordered by floor then label ascending so
     * that callers receive the "nearest" slots first without additional sorting.
     *
     * <p>Implementations must return <em>live object references</em> from the
     * underlying store (not defensive copies) so that the {@code synchronized}
     * block inside {@link #occupySlot} operates on the canonical slot instance
     * and the CAS is truly atomic. Returning copies would break the locking
     * contract.
     *
     * @param buildingId the building to search within
     * @param sizes      the acceptable slot sizes (non-null, non-empty)
     * @return ordered list of matching available slots; empty if none found
     */
    List<ParkingSlot> findAvailableByBuildingAndSizes(String buildingId, List<SlotSize> sizes);

    /**
     * Attempts to mark the slot as OCCUPIED using optimistic locking (CAS).
     *
     * <p>The update succeeds only when the slot's current version equals
     * {@code expectedVersion} AND its status is AVAILABLE. Both checks and the
     * subsequent mutation must happen atomically (i.e. under the same monitor
     * or within the same DB transaction) to prevent a TOCTOU race. On success
     * the version is incremented by one so the next CAS attempt with the old
     * version will correctly fail.
     *
     * <p>A {@code false} return is not an error; it is the normal signal that
     * another thread won the race and the caller should retry with a fresh read.
     *
     * @param slotId          the slot to occupy
     * @param expectedVersion the version the caller read when selecting the slot
     * @return {@code true} if the CAS succeeded; {@code false} if the version
     *         has changed or the slot is no longer AVAILABLE
     */
    boolean occupySlot(String slotId, long expectedVersion);

    /**
     * Returns the slot to AVAILABLE status unconditionally.
     *
     * <p>No CAS is needed here because only the single thread processing a
     * specific ticket's exit event will ever call this method for that slot —
     * there is no competing writer for the release transition.
     *
     * @param slotId the slot to release
     */
    void freeSlot(String slotId);
}
