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
 * Handles vehicle entry: duplicate-entry guard, slot assignment with CAS retry,
 * and ticket creation.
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

        List<SlotSize> compatibleSizes = assignmentStrategy.compatibleSizes(vehicleType);

        for (int attempt = 0; attempt < MAX_CAS_RETRIES; attempt++) {
            List<ParkingSlot> available = slotRepository.findAvailableByBuildingAndSizes(buildingId, compatibleSizes);

            if (available.isEmpty()) {
                throw new LotFullException(vehicleType);
            }

            ParkingSlot chosen = assignmentStrategy.selectSlot(available);
            if (chosen == null) {
                throw new LotFullException(vehicleType);
            }

            boolean acquired = slotRepository.occupySlot(chosen.getId(), chosen.getVersion());
            if (acquired) {
                ParkingTicket ticket = new ParkingTicket(buildingId, chosen.getId(),
                        licensePlate, vehicleType, entryGateId);
                ticketRepository.save(ticket);
                return ticket;
            }
            // CAS failed — another thread grabbed this slot; retry with a fresh query
        }

        throw new RuntimeException("Failed to assign slot after retries");
    }
}
