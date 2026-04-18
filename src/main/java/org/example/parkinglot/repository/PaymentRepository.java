package org.example.parkinglot.repository;

import org.example.parkinglot.model.Payment;

/**
 * Persistence contract for {@link Payment} entities.
 *
 * <p><b>Architectural role:</b> Beyond basic CRUD this interface carries the
 * idempotency contract for the payment flow. The combination of {@link #save}
 * (which must index on {@code idempotencyKey}) and {@link #findByIdempotencyKey}
 * (an O(1) dedup lookup) allows {@link org.example.parkinglot.service.PaymentService}
 * to detect and short-circuit a retried request before any money moves.
 */
public interface PaymentRepository {

    /**
     * Persists a new payment or updates an existing one (upsert semantics keyed on id).
     *
     * <p>Implementations must also index the record by its {@code idempotencyKey}
     * so that {@link #findByIdempotencyKey} can return it in O(1). In a relational
     * database this corresponds to maintaining a UNIQUE index on the idempotency_key column.
     *
     * @param payment the payment to persist (non-null)
     */
    void save(Payment payment);

    /**
     * Retrieves a payment by its idempotency key.
     *
     * <p>Called by {@link org.example.parkinglot.service.PaymentService} as the
     * first step of every payment request. If a record is found, the existing
     * Payment is returned immediately and the gateway is never contacted again,
     * preventing double-charging on network-retry scenarios.
     *
     * @param idempotencyKey the caller-supplied idempotency key
     * @return the matching payment, or {@code null} if not found
     */
    Payment findByIdempotencyKey(String idempotencyKey);
}
