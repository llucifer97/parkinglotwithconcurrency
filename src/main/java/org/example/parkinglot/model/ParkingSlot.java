package org.example.parkinglot.model;

/**
 * Represents a physical parking slot in a building floor.
 *
 * <p>This is the central entity around which the system's concurrency control revolves.
 * The mutable fields {@code status} and {@code version} are the only fields ever written
 * after construction, and both must be mutated together inside a {@code synchronized} block
 * (see {@link org.example.parkinglot.repository.inmemory.InMemoryParkingSlotRepository#occupySlot})
 * to guarantee atomic compare-and-swap semantics.
 */
public class ParkingSlot {

    private final String id;
    private final String floorId;
    private final String buildingId;
    // Human-readable position label (e.g. "A1", "B3"); used as a secondary sort key
    // so slots on the same floor are presented in alphanumeric order to callers.
    private final String label;
    // Constrains which vehicle types may legally use this slot (drives compatibility
    // filtering in FallbackSlotAssignmentStrategy and selectSlot's ordinal sort).
    private final SlotSize slotSize;
    private SlotStatus status;
    // Optimistic lock counter. Incremented atomically on every successful occupySlot
    // call so that a concurrent thread holding a stale reference can detect the race:
    // if its expectedVersion no longer matches this field, the CAS must be rejected.
    // Equivalent to a @Version column in a JPA entity.
    private long version;

    public ParkingSlot(String id, String floorId, String buildingId, String label,
                       SlotSize slotSize, SlotStatus status, long version) {
        this.id = id;
        this.floorId = floorId;
        this.buildingId = buildingId;
        this.label = label;
        this.slotSize = slotSize;
        this.status = status;
        this.version = version;
    }

    public String getId() {
        return id;
    }

    public String getFloorId() {
        return floorId;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public String getLabel() {
        return label;
    }

    public SlotSize getSlotSize() {
        return slotSize;
    }

    public SlotStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public boolean isAvailable() {
        return SlotStatus.AVAILABLE.equals(this.status);
    }

    public void setStatus(SlotStatus status) {
        this.status = status;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
