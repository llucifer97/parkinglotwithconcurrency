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
 * In-memory implementation of {@link ParkingSlotRepository} that simulates
 * database-level optimistic locking using per-object {@code synchronized} blocks.
 *
 * <p><b>Why ConcurrentHashMap is not enough on its own:</b> {@link ConcurrentHashMap}
 * makes individual map operations (get/put) thread-safe, but it does not make a
 * read-then-write sequence (read version, check status, set OCCUPIED, increment version)
 * atomic. A second thread could read the same slot between our read and our write and
 * also see it as AVAILABLE. The {@code synchronized(slot)} block closes that window by
 * making the entire CAS critical section exclusive to one thread at a time per slot.
 *
 * <p><b>Why synchronize on the slot instance rather than {@code this}:</b> Locking on
 * {@code this} would serialize all slot assignments across the entire lot, regardless of
 * which slot is being contested. Locking on the individual slot object means two threads
 * competing for <em>different</em> slots never block each other — only genuine contention
 * on the same slot causes a thread to wait.
 *
 * <p><b>Live references:</b> {@link #findAvailableByBuildingAndSizes} returns the actual
 * {@link ParkingSlot} objects stored in the map (not copies). This is intentional:
 * {@link #occupySlot} retrieves the same reference via {@code slots.get(slotId)} and then
 * synchronizes on it. If the finder returned copies, the {@code synchronized} block would
 * operate on a different object instance and the mutual exclusion guarantee would be lost.
 */
public class InMemoryParkingSlotRepository implements ParkingSlotRepository {

    // Primary store: slotId → ParkingSlot. ConcurrentHashMap ensures safe concurrent
    // reads and structural modifications (addSlot), but NOT multi-step read-modify-write
    // sequences — those are protected by synchronized(slot) in occupySlot/freeSlot.
    private final ConcurrentHashMap<String, ParkingSlot> slots = new ConcurrentHashMap<>();

    /**
     * Seeds the repository with a slot. Intended for test/demo setup only.
     *
     * @param slot the slot to add
     */
    public void addSlot(ParkingSlot slot) {
        slots.put(slot.getId(), slot);
    }

    /**
     * Returns live slot references sorted by floor then label so that the
     * assignment strategy receives candidates in "nearest first" order.
     *
     * <p>The status filter here is a best-effort snapshot read — a slot returned
     * as AVAILABLE may be occupied by the time the caller attempts to claim it.
     * That race is resolved by the CAS in {@link #occupySlot}; no stronger guarantee
     * is needed from this read path.
     */
    @Override
    public List<ParkingSlot> findAvailableByBuildingAndSizes(String buildingId, List<SlotSize> sizes) {
        return slots.values().stream()
                .filter(slot -> buildingId.equals(slot.getBuildingId()))
                .filter(slot -> SlotStatus.AVAILABLE.equals(slot.getStatus()))
                .filter(slot -> sizes.contains(slot.getSlotSize()))
                // Sort by floor first so ground-floor slots are preferred, then by label
                // within a floor to give deterministic, human-friendly ordering.
                .sorted(Comparator.comparing(ParkingSlot::getFloorId)
                        .thenComparing(ParkingSlot::getLabel))
                .collect(Collectors.toList());
    }

    /**
     * CAS critical section: atomically verifies and transitions a slot from
     * AVAILABLE to OCCUPIED.
     *
     * <p>This {@code synchronized} block is the in-memory equivalent of the SQL:
     * <pre>
     *   UPDATE parking_slot
     *   SET    status = 'OCCUPIED', version = version + 1
     *   WHERE  id      = :slotId
     *     AND  version = :expectedVersion
     *     AND  status  = 'AVAILABLE'
     * </pre>
     * If another thread already incremented the version between our caller's
     * {@code findAvailableByBuildingAndSizes} read and this call, the version
     * check fails and we return {@code false}, signalling {@link
     * org.example.parkinglot.service.EntryService} to discard the stale candidate
     * and retry. This is equivalent to the UPDATE affecting 0 rows (rowCount = 0).
     *
     * <p>Both the version check and the status check must happen inside the same
     * synchronized block. Checking version outside and status inside (or vice versa)
     * would still allow a TOCTOU window.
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
            // Version check: detects if any other thread has modified this slot since
            // the caller last read it. A mismatch means our view is stale — abort CAS.
            // Status check: guards against RESERVED / OUT_OF_SERVICE slots that happen
            // to share the same version value (defensive, but cheap to include).
            if (slot.getVersion() != expectedVersion || !SlotStatus.AVAILABLE.equals(slot.getStatus())) {
                return false;
            }
            slot.setStatus(SlotStatus.OCCUPIED);
            // Increment version so the next thread holding a stale expectedVersion
            // will fail its own CAS, preventing any double-occupation.
            slot.setVersion(slot.getVersion() + 1);
            return true;
        }
    }

    /**
     * Releases a slot back to AVAILABLE.
     *
     * <p>No version check (CAS) is performed here because {@code freeSlot} is only
     * ever called from the exit flow, which is driven by a specific ticket. Only one
     * thread processes a given ticket's exit at a time, so there is no competing writer
     * for the release transition — a simple unconditional write inside a synchronized
     * block is sufficient to ensure visibility across threads.
     */
    @Override
    public void freeSlot(String slotId) {
        ParkingSlot slot = slots.get(slotId);
        if (slot != null) {
            // synchronized ensures the status write is visible to all threads immediately,
            // even though we are not performing a conditional (CAS) check here.
            synchronized (slot) {
                slot.setStatus(SlotStatus.AVAILABLE);
            }
        }
    }
}
