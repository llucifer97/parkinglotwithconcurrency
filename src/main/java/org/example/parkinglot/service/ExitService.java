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
 * Orchestrates the vehicle-exit workflow: closes the active session and produces a fee for payment.
 *
 * <p><b>Architectural role:</b> ExitService is the boundary between the parking session (ticket
 * lifecycle) and the billing domain. It deliberately does not process payment itself — separating
 * "how much do you owe?" from "please charge the customer" keeps each service focused and allows
 * the payment step to be retried independently if the gateway is slow or unavailable.
 *
 * <p><b>Pattern — slab-based strategy delegation:</b> Pricing rules are stored as ordered slabs
 * (e.g. "first 2 h free, next 4 h at $5/h, thereafter $8/h") and are loaded per building + vehicle
 * type at exit time. Delegating the slab walk to {@link org.example.parkinglot.strategy.PricingStrategy}
 * means the service stays stable as pricing rules change — only the strategy and the slab data need
 * to be updated.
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

        // Capture wall-clock exit time once so both the ticket record and the
        // pricing calculation use the exact same instant.
        Instant exitTime = Instant.now();
        ticket.setExitTime(exitTime);
        ticket.setExitGateId(exitGateId);
        // Transition to PENDING_PAYMENT before pricing so the ticket is in a
        // consistent terminal-session state even if the pricing call throws.
        ticket.setStatus(TicketStatus.PENDING_PAYMENT);

        // Load the ordered slab schedule for this building + vehicle type.
        // Slabs define the rate tiers; the strategy owns the logic for walking them.
        List<PricingSlab> slabs = pricingSlabRepository.findByBuildingAndVehicleType(
                ticket.getBuildingId(), ticket.getVehicleType());

        // The strategy iterates through the slabs in order, consuming minutes from
        // each tier until the full duration is accounted for, then sums to a total.
        PricingBreakdown breakdown = pricingStrategy.calculate(
                ticket.getVehicleType(), ticket.getEntryTime(), exitTime, slabs, gracePeriodMinutes);

        // Snapshot the calculated amount onto the ticket so PaymentService never
        // needs to recalculate — the amount is immutable from this point forward.
        ticket.setAmount(breakdown.getTotal());
        ticketRepository.save(ticket);

        return breakdown;
    }
}
