package org.example.parkinglot.repository;

import org.example.parkinglot.model.ParkingTicket;

/**
 * Persistence contract for {@link ParkingTicket} entities.
 *
 * <p><b>Architectural role:</b> Acts as the source of truth for whether a vehicle
 * is currently inside a building. The {@link #findActiveByBuildingAndPlate} query
 * is the gatekeeper that prevents a second ticket from being issued for a vehicle
 * that has not yet exited, enforcing the one-session-per-vehicle-per-building invariant.
 */
public interface ParkingTicketRepository {

    /**
     * Persists a new ticket or updates an existing one (upsert semantics keyed on id).
     *
     * @param ticket the ticket to persist (non-null)
     */
    void save(ParkingTicket ticket);

    /**
     * Retrieves a ticket by its unique id.
     *
     * @param ticketId the ticket identifier
     * @return the ticket, or {@code null} if not found
     */
    ParkingTicket findById(String ticketId);

    /**
     * Finds a ticket whose status is ACTIVE or PENDING_PAYMENT for the given
     * building and license plate combination. Used to prevent issuing a second
     * ticket for a vehicle that is already parked.
     *
     * @param buildingId     the building to search within
     * @param licensePlate   the vehicle's license plate
     * @return the matching ticket, or {@code null} if none is found
     */
    ParkingTicket findActiveByBuildingAndPlate(String buildingId, String licensePlate);
}
