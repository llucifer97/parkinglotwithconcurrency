package org.example.parkinglot.service;

import org.example.parkinglot.exception.InvalidTicketStateException;
import org.example.parkinglot.exception.TicketNotFoundException;
import org.example.parkinglot.gateway.PaymentGateway;
import org.example.parkinglot.gateway.PaymentResult;
import org.example.parkinglot.model.Payment;
import org.example.parkinglot.model.PaymentMethod;
import org.example.parkinglot.model.PaymentStatus;
import org.example.parkinglot.model.ParkingTicket;
import org.example.parkinglot.model.TicketStatus;
import org.example.parkinglot.repository.ParkingSlotRepository;
import org.example.parkinglot.repository.ParkingTicketRepository;
import org.example.parkinglot.repository.PaymentRepository;

/**
 * Orchestrates the payment workflow and owns the post-payment state transitions.
 *
 * <p><b>Architectural role:</b> PaymentService sits between the customer-facing API and the
 * external payment gateway, acting as a façade that enforces business invariants (correct
 * ticket state, no double-charge) before touching the gateway. It also coordinates the
 * two writes that must follow a successful charge — marking the ticket PAID and freeing the
 * slot — so neither the ticket repository nor the slot repository needs to know about each other.
 *
 * <p><b>Pattern — at-most-once charging via idempotency key:</b> The caller supplies a
 * stable idempotency key (typically a UUID generated at request time). If a network timeout
 * causes the client to retry, this service detects the duplicate key and returns the already-
 * persisted result without hitting the gateway again. This prevents the customer from being
 * charged twice for a single parking session.
 */
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ParkingTicketRepository ticketRepository;
    private final ParkingSlotRepository slotRepository;
    private final PaymentGateway paymentGateway;

    public PaymentService(PaymentRepository paymentRepository,
                          ParkingTicketRepository ticketRepository,
                          ParkingSlotRepository slotRepository,
                          PaymentGateway paymentGateway) {
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
        this.slotRepository = slotRepository;
        this.paymentGateway = paymentGateway;
    }

    /**
     * Processes a payment for the given ticket.
     *
     * <p>If a payment with the same {@code idempotencyKey} already exists it is
     * returned immediately without re-charging, making this method safe to retry.
     * The slot is freed only when the gateway reports SUCCESS so that a failed
     * payment attempt does not accidentally unpark the vehicle.
     *
     * @param ticketId        the ticket being paid
     * @param method          the payment method chosen by the customer
     * @param idempotencyKey  caller-supplied key to deduplicate retried requests
     * @return the persisted {@link Payment} record
     * @throws TicketNotFoundException     if no ticket with the given id exists
     * @throws InvalidTicketStateException if the ticket is not in PENDING_PAYMENT status
     */
    public Payment processPayment(String ticketId, PaymentMethod method, String idempotencyKey) {
        // Idempotency check must come first, before any validation, so that a retried
        // request that originally succeeded is never rejected on a now-stale ticket state.
        Payment existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            return existing;
        }

        ParkingTicket ticket = ticketRepository.findById(ticketId);
        if (ticket == null) {
            throw new TicketNotFoundException(ticketId);
        }
        // Guard against paying a ticket that has not yet been through exit, or one that
        // was already paid — both would indicate a client sequencing error.
        if (!TicketStatus.PENDING_PAYMENT.equals(ticket.getStatus())) {
            throw new InvalidTicketStateException(ticketId, TicketStatus.PENDING_PAYMENT);
        }

        // Delegate the actual charge to the gateway abstraction; we pass the idempotency
        // key through so the gateway can also deduplicate on its end if needed.
        PaymentResult result = paymentGateway.charge(ticket.getAmount(), method, idempotencyKey);

        // Persist the payment record regardless of outcome so declined attempts are auditable.
        Payment payment = new Payment(ticketId, method, ticket.getAmount(),
                result.getStatus(), idempotencyKey);
        payment.setGatewayTxnId(result.getGatewayTxnId());
        paymentRepository.save(payment);

        // Only free the slot and close the ticket on a confirmed SUCCESS.
        // A FAILED or PENDING gateway response means the vehicle may still be parked,
        // so we must not release the slot prematurely.
        if (PaymentStatus.SUCCESS.equals(result.getStatus())) {
            ticket.setStatus(TicketStatus.PAID);
            ticketRepository.save(ticket);
            slotRepository.freeSlot(ticket.getSlotId());
        }

        return payment;
    }
}
