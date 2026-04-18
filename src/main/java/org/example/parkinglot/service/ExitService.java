package org.example.parkinglot.service;

import org.example.parkinglot.exception.InvalidTicketStateException;
import org.example.parkinglot.exception.TicketNotFoundException;
import org.example.parkinglot.model.PricingBreakdown;
import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.TicketStatus;
import org.example.parkinglot.model.ParkingTicket;
import org.example.parkinglot.repository.ParkingTicketRepository;
import org.example.parkinglot.repository.PricingSlabRepository;
import org.example.parkinglot.strategy.PricingStrategy;

import java.time.Instant;
import java.util.List;

/**
 * Handles vehicle exit: captures exit time, calculates the fee, and transitions
 * the ticket to PENDING_PAYMENT so the customer can proceed to payment.
 */
public class ExitService {

    private final ParkingTicketRepository ticketRepository;
    private final PricingSlabRepository pricingSlabRepository;
    private final PricingStrategy pricingStrategy;
    private final int gracePeriodMinutes;

    public ExitService(ParkingTicketRepository ticketRepository,
                       PricingSlabRepository pricingSlabRepository,
                       PricingStrategy pricingStrategy,
                       int gracePeriodMinutes) {
        this.ticketRepository = ticketRepository;
        this.pricingSlabRepository = pricingSlabRepository;
        this.pricingStrategy = pricingStrategy;
        this.gracePeriodMinutes = gracePeriodMinutes;
    }

    /**
     * Records the vehicle's exit, computes the parking fee, and transitions
     * the ticket status to PENDING_PAYMENT.
     *
     * @param ticketId    the id of the ticket to close out
     * @param exitGateId  the gate through which the vehicle is exiting
     * @return a {@link PricingBreakdown} detailing the charge and per-slab lines
     * @throws TicketNotFoundException     if no ticket with the given id exists
     * @throws InvalidTicketStateException if the ticket is not in ACTIVE status
     */
    public PricingBreakdown initiateExit(String ticketId, String exitGateId) {
        ParkingTicket ticket = ticketRepository.findById(ticketId);
        if (ticket == null) {
            throw new TicketNotFoundException(ticketId);
        }
        if (!TicketStatus.ACTIVE.equals(ticket.getStatus())) {
            throw new InvalidTicketStateException(ticketId, TicketStatus.ACTIVE);
        }

        Instant exitTime = Instant.now();
        ticket.setExitTime(exitTime);
        ticket.setExitGateId(exitGateId);
        ticket.setStatus(TicketStatus.PENDING_PAYMENT);

        List<PricingSlab> slabs = pricingSlabRepository.findByBuildingAndVehicleType(
                ticket.getBuildingId(), ticket.getVehicleType());

        PricingBreakdown breakdown = pricingStrategy.calculate(
                ticket.getVehicleType(), ticket.getEntryTime(), exitTime, slabs, gracePeriodMinutes);

        ticket.setAmount(breakdown.getTotal());
        ticketRepository.save(ticket);

        return breakdown;
    }
}
