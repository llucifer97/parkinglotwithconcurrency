package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents the receipt issued to a vehicle when it enters a building.
 *
 * <p>A ticket is the authoritative record of a parking session. Its lifecycle
 * follows the state machine:
 * <pre>
 *   ACTIVE  →  PENDING_PAYMENT  →  PAID  →  EXITED
 * </pre>
 * The constructor intentionally auto-generates the id and sets entryTime so
 * that no caller can supply a forged entry time, keeping the billable duration
 * tamper-proof.
 */
public class ParkingTicket {

    // UUID generated at construction time; serves as the primary key and is
    // included on the physical ticket handed to the driver.
    private final String id;
    private final String buildingId;
    private final String slotId;
    private final String licensePlate;
    private final VehicleType vehicleType;
    private final String entryGateId;
    private String exitGateId;
    // Captured once at construction and intentionally final — it must never be
    // altered after issuance because it is the start of the billable window.
    private final Instant entryTime;
    private Instant exitTime;
    private TicketStatus status;
    // Populated by ExitService after the pricing strategy computes the fee.
    private BigDecimal amount;

    /**
     * Creates a new ACTIVE ticket for the given vehicle entering a building.
     *
     * <p>The id is a random UUID and entryTime is set to {@code Instant.now()}
     * so that neither can be influenced by the caller — this is intentional to
     * prevent clock-skew or replay manipulation of the fee calculation.
     */
    public ParkingTicket(String buildingId, String slotId, String licensePlate,
                         VehicleType vehicleType, String entryGateId) {
        // UUID guarantees global uniqueness without requiring a DB sequence,
        // which is important in multi-node / in-memory test scenarios alike.
        this.id = UUID.randomUUID().toString();
        this.buildingId = buildingId;
        this.slotId = slotId;
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.entryGateId = entryGateId;
        // Capture wall-clock entry time immediately; this becomes the T0 for fee calculation.
        this.entryTime = Instant.now();
        // Every new ticket begins life as ACTIVE; state transitions are managed by the services.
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
