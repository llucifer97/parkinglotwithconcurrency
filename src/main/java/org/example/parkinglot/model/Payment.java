package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a single payment attempt against a parking ticket.
 *
 * <p>The {@code idempotencyKey} field is the primary defence against double-charging.
 * In a production system this field would carry a UNIQUE database constraint so that
 * a second INSERT with the same key is rejected at the persistence layer. In this
 * in-memory implementation the same invariant is enforced by
 * {@link org.example.parkinglot.repository.inmemory.InMemoryPaymentRepository}'s
 * secondary map, which is checked before any gateway call is made.
 */
public class Payment {

    // UUID primary key; stable across status updates so it can be used for audit logs.
    private final String id;
    private final String ticketId;
    private final PaymentMethod method;
    private final BigDecimal amount;
    // Mutable because the gateway call happens after the record is first saved
    // (PENDING), then updated to SUCCESS or FAILED once the gateway responds.
    private PaymentStatus status;
    // Set by the gateway after a successful charge; useful for reconciliation and refunds.
    private String gatewayTxnId;
    // Caller-supplied key (typically ticketId + paymentMethod) that lets the system
    // recognise a retried request and return the existing Payment instead of charging again.
    // Equivalent to a UNIQUE constraint column in production schema.
    private final String idempotencyKey;
    // Wall-clock creation time stored for audit and TTL-based idempotency expiry.
    private final Instant createdAt;

    public Payment(String ticketId, PaymentMethod method, BigDecimal amount,
                   PaymentStatus status, String idempotencyKey) {
        this.id = UUID.randomUUID().toString();
        this.ticketId = ticketId;
        this.method = method;
        this.amount = amount;
        this.status = status;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getGatewayTxnId() {
        return gatewayTxnId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public void setGatewayTxnId(String gatewayTxnId) {
        this.gatewayTxnId = gatewayTxnId;
    }
}
