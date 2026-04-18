package org.example.parkinglot.model;

public class ParkingSlot {

    private final String id;
    private final String floorId;
    private final String buildingId;
    private final String label;
    private final SlotSize slotSize;
    private SlotStatus status;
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
