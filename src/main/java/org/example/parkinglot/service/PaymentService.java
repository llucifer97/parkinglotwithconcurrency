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
 * Handles payment processing: idempotency check, gateway charge, and
 * post-payment state transitions (ticket marked PAID, slot freed).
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
        // Idempotency check — return the existing payment without re-charging
        Payment existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            return existing;
        }

        ParkingTicket ticket = ticketRepository.findById(ticketId);
        if (ticket == null) {
            throw new TicketNotFoundException(ticketId);
        }
        if (!TicketStatus.PENDING_PAYMENT.equals(ticket.getStatus())) {
            throw new InvalidTicketStateException(ticketId, TicketStatus.PENDING_PAYMENT);
        }

        PaymentResult result = paymentGateway.charge(ticket.getAmount(), method, idempotencyKey);

        Payment payment = new Payment(ticketId, method, ticket.getAmount(),
                result.getStatus(), idempotencyKey);
        payment.setGatewayTxnId(result.getGatewayTxnId());
        paymentRepository.save(payment);

        if (PaymentStatus.SUCCESS.equals(result.getStatus())) {
            ticket.setStatus(TicketStatus.PAID);
            ticketRepository.save(ticket);
            slotRepository.freeSlot(ticket.getSlotId());
        }

        return payment;
    }
}
