package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.Payment;
import org.example.parkinglot.repository.PaymentRepository;

import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of {@link PaymentRepository} using a dual-map design.
 *
 * <p><b>Why two maps:</b> A single map keyed by payment id would require a full scan
 * to answer "has this idempotency key been seen before?", which is called on every
 * payment request. The secondary {@code byIdempotencyKey} map trades a small amount
 * of extra memory for O(1) dedup lookup — the same trade-off a database makes when
 * you add a UNIQUE index on the {@code idempotency_key} column.
 *
 * <p><b>Consistency between the two maps:</b> Both maps are updated in {@link #save}
 * within the same method call (not transactionally). In a single-JVM in-memory store
 * this is safe because {@link ConcurrentHashMap#put} is individually atomic and the
 * worst a crash between the two puts could do is leave {@code byId} with a record
 * that {@code byIdempotencyKey} does not yet have — which is the safer of the two
 * inconsistencies (the dedup check would miss the record and allow a retry, rather
 * than blocking a legitimate request). A production implementation would wrap both
 * writes in a DB transaction.
 */
public class InMemoryPaymentRepository implements PaymentRepository {

    // Primary lookup path: paymentId → Payment (used for status updates and audit).
    private final ConcurrentHashMap<String, Payment> byId = new ConcurrentHashMap<>();
    // Secondary index: idempotencyKey → Payment. Enables O(1) duplicate detection
    // in PaymentService before any gateway call is made, mirroring a DB UNIQUE index.
    private final ConcurrentHashMap<String, Payment> byIdempotencyKey = new ConcurrentHashMap<>();

    /**
     * Persists the payment in both maps atomically from the caller's perspective.
     * The idempotency key index is updated second so that if the first put succeeds
     * but the second does not (in theory), the dedup guard simply misses one entry
     * rather than blocking future legitimate payments.
     */
    @Override
    public void save(Payment payment) {
        byId.put(payment.getId(), payment);
        // Populate the secondary index so findByIdempotencyKey can answer in O(1).
        byIdempotencyKey.put(payment.getIdempotencyKey(), payment);
    }

    @Override
    public Payment findByIdempotencyKey(String idempotencyKey) {
        // O(1) hash lookup — this is called on every payment request, so performance matters.
        return byIdempotencyKey.get(idempotencyKey);
    }
}
