package org.example.parkinglot.repository;

import org.example.parkinglot.model.Payment;

/**
 * Persistence contract for {@link Payment} entities.
 */
public interface PaymentRepository {

    /**
     * Persists a new payment or updates an existing one (upsert semantics keyed on id).
     *
     * @param payment the payment to persist (non-null)
     */
    void save(Payment payment);

    /**
     * Retrieves a payment by its idempotency key. Used to safely deduplicate
     * retried payment requests from the client.
     *
     * @param idempotencyKey the caller-supplied idempotency key
     * @return the matching payment, or {@code null} if not found
     */
    Payment findByIdempotencyKey(String idempotencyKey);
}
