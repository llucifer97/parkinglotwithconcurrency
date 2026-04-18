package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class Payment {

    private final String id;
    private final String ticketId;
    private final PaymentMethod method;
    private final BigDecimal amount;
    private PaymentStatus status;
    private String gatewayTxnId;
    private final String idempotencyKey;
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
