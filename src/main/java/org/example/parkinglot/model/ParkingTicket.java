package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class ParkingTicket {

    private final String id;
    private final String buildingId;
    private final String slotId;
    private final String licensePlate;
    private final VehicleType vehicleType;
    private final String entryGateId;
    private String exitGateId;
    private final Instant entryTime;
    private Instant exitTime;
    private TicketStatus status;
    private BigDecimal amount;

    public ParkingTicket(String buildingId, String slotId, String licensePlate,
                         VehicleType vehicleType, String entryGateId) {
        this.id = UUID.randomUUID().toString();
        this.buildingId = buildingId;
        this.slotId = slotId;
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.entryGateId = entryGateId;
        this.entryTime = Instant.now();
        this.status = TicketStatus.ACTIVE;
    }

    public String getId() {
        return id;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public String getEntryGateId() {
        return entryGateId;
    }

    public String getExitGateId() {
        return exitGateId;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public Instant getExitTime() {
        return exitTime;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setExitGateId(String exitGateId) {
        this.exitGateId = exitGateId;
    }

    public void setExitTime(Instant exitTime) {
        this.exitTime = exitTime;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
