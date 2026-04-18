package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.ParkingTicket;
import org.example.parkinglot.model.TicketStatus;
import org.example.parkinglot.repository.ParkingTicketRepository;

import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of {@link ParkingTicketRepository} backed by a
 * {@link ConcurrentHashMap} keyed on ticket id.
 */
public class InMemoryParkingTicketRepository implements ParkingTicketRepository {

    private final ConcurrentHashMap<String, ParkingTicket> tickets = new ConcurrentHashMap<>();

    @Override
    public void save(ParkingTicket ticket) {
        tickets.put(ticket.getId(), ticket);
    }

    @Override
    public ParkingTicket findById(String ticketId) {
        return tickets.get(ticketId);
    }

    /**
     * Iterates all stored tickets to find one whose building, license plate, and
     * status (ACTIVE or PENDING_PAYMENT) all match. In a production system this
     * scan would be replaced by a secondary index or dedicated query.
     */
    @Override
    public ParkingTicket findActiveByBuildingAndPlate(String buildingId, String licensePlate) {
        for (ParkingTicket ticket : tickets.values()) {
            if (buildingId.equals(ticket.getBuildingId())
                    && licensePlate.equals(ticket.getLicensePlate())
                    && isActiveStatus(ticket.getStatus())) {
                return ticket;
            }
        }
        return null;
    }

    private boolean isActiveStatus(TicketStatus status) {
        return TicketStatus.ACTIVE.equals(status) || TicketStatus.PENDING_PAYMENT.equals(status);
    }
}
