package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.ParkingTicket;
import org.example.parkinglot.model.TicketStatus;
import org.example.parkinglot.repository.ParkingTicketRepository;

import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of {@link ParkingTicketRepository} backed by a
 * {@link ConcurrentHashMap} keyed on ticket id.
 *
 * <p>Ticket records are never deleted from the map — they are only status-transitioned.
 * This mirrors how a production database would retain historical records for audit,
 * and it means the map grows monotonically with each parking session.
 */
public class InMemoryParkingTicketRepository implements ParkingTicketRepository {

    // ticketId → ParkingTicket. ConcurrentHashMap ensures safe concurrent reads
    // and puts; finer-grained locking is not needed because each ticket is only
    // ever mutated by the single thread servicing that ticket's exit/payment flow.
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
     * status (ACTIVE or PENDING_PAYMENT) all match.
     *
     * <p>This is an O(n) scan over all tickets. In a production system it would be
     * replaced by a secondary index on (buildingId, licensePlate, status) to keep
     * entry-gate latency constant regardless of total ticket volume.
     *
     * <p>PENDING_PAYMENT is intentionally included in the "active" check because the
     * vehicle is still physically parked at that point — only after payment is confirmed
     * and the gate opens does the session truly end. Including it prevents a second entry
     * ticket from being issued during the brief window between exit request and payment.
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

    /**
     * Returns true for any status where the vehicle is still considered inside the
     * building (i.e. the session has not yet been fully closed).
     */
    private boolean isActiveStatus(TicketStatus status) {
        return TicketStatus.ACTIVE.equals(status) || TicketStatus.PENDING_PAYMENT.equals(status);
    }
}
