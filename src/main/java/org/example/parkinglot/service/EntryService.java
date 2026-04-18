package org.example.parkinglot.service;

import org.example.parkinglot.exception.DuplicateTicketException;
import org.example.parkinglot.exception.LotFullException;
import org.example.parkinglot.model.ParkingSlot;
import org.example.parkinglot.model.ParkingTicket;
import org.example.parkinglot.model.SlotSize;
import org.example.parkinglot.model.VehicleType;
import org.example.parkinglot.repository.ParkingSlotRepository;
import org.example.parkinglot.repository.ParkingTicketRepository;
import org.example.parkinglot.strategy.SlotAssignmentStrategy;

import java.util.List;

/**
 * Orchestrates the vehicle-entry workflow and owns the concurrency contract for slot assignment.
 *
 * <p><b>Architectural role:</b> This is the write-path entry point. It is the only place in the
 * system that creates tickets and transitions slots from AVAILABLE to OCCUPIED, so it is the
 * correct layer at which to enforce the "one slot per vehicle" invariant.
 *
 * <p><b>Pattern — optimistic concurrency (CAS loop):</b> Rather than holding a pessimistic lock
 * across the read-then-write sequence, we read a candidate slot optimistically and then attempt
 * a compare-and-swap on its version field. If the CAS fails it means another thread beat us to
 * that slot, so we discard our stale candidate and re-query — at most {@value MAX_CAS_RETRIES}
 * times. This keeps the happy path lock-free while still guaranteeing correctness under
 * concurrent load.
 */
public class EntryService {

    private static final int MAX_CAS_RETRIES = 3;

    private final ParkingSlotRepository slotRepository;
    private final ParkingTicketRepository ticketRepository;
    private final SlotAssignmentStrategy assignmentStrategy;

    public EntryService(ParkingSlotRepository slotRepository,
                        ParkingTicketRepository ticketRepository,
                        SlotAssignmentStrategy assignmentStrategy) {
        this.slotRepository = slotRepository;
        this.ticketRepository = ticketRepository;
        this.assignmentStrategy = assignmentStrategy;
    }

    /**
     * Issues a parking ticket for an arriving vehicle.
     *
     * <p>The method performs a CAS retry loop (up to {@value MAX_CAS_RETRIES} attempts)
     * to handle the case where another thread occupies a slot between the read and
     * the update. Each iteration re-queries available slots so the candidate list
     * is always fresh.
     *
     * @param buildingId    the building the vehicle is entering
     * @param licensePlate  the vehicle's registration plate
     * @param vehicleType   the type of vehicle
     * @param entryGateId   the gate through which the vehicle is entering
     * @return a newly created, ACTIVE {@link ParkingTicket}
     * @throws DuplicateTicketException if the vehicle already has an active ticket in this building
     * @throws LotFullException         if no compatible slot is available after reading
     * @throws RuntimeException         if all CAS retries are exhausted without acquiring a slot
     */
    public ParkingTicket issueTicket(String buildingId, String licensePlate,
                                     VehicleType vehicleType, String entryGateId) {

        // Guard: prevent a vehicle from entering twice in the same building
        ParkingTicket existing = ticketRepository.findActiveByBuildingAndPlate(buildingId, licensePlate);
        if (existing != null) {
            throw new DuplicateTicketException(licensePlate);
        }

        // Ask the strategy which slot sizes this vehicle type may legally use.
        // Computed once outside the loop because vehicle type never changes across retries.
        List<SlotSize> compatibleSizes = assignmentStrategy.compatibleSizes(vehicleType);

        for (int attempt = 0; attempt < MAX_CAS_RETRIES; attempt++) {
            // Re-query on every attempt so we never operate on a slot list that has already
            // been partially consumed by concurrent threads since the last iteration.
            List<ParkingSlot> available = slotRepository.findAvailableByBuildingAndSizes(buildingId, compatibleSizes);

            if (available.isEmpty()) {
                // No slots exist at all for this vehicle type — no point retrying.
                throw new LotFullException(vehicleType);
            }

            // Delegate the "which slot" decision to the strategy (e.g. nearest-gate, smallest-fit).
            ParkingSlot chosen = assignmentStrategy.selectSlot(available);
            if (chosen == null) {
                throw new LotFullException(vehicleType);
            }

            // Critical section: the version field acts as an optimistic lock.
            // occupySlot issues "UPDATE … WHERE id=? AND version=?" — if another thread
            // already incremented the version, the update affects 0 rows and returns false.
            boolean acquired = slotRepository.occupySlot(chosen.getId(), chosen.getVersion());
            if (acquired) {
                ParkingTicket ticket = new ParkingTicket(buildingId, chosen.getId(),
                        licensePlate, vehicleType, entryGateId);
                ticketRepository.save(ticket);
                return ticket;
            }
            // CAS failed — another thread grabbed this slot between our read and write; retry with a fresh query.
        }

        // All retries exhausted, which indicates extreme contention (very rare in practice).
        throw new RuntimeException("Failed to assign slot after retries");
    }
}
