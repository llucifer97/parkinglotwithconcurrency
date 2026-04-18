package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.Payment;
import org.example.parkinglot.repository.PaymentRepository;

import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of {@link PaymentRepository} backed by two
 * {@link ConcurrentHashMap} instances: one keyed by payment id and a
 * secondary one keyed by idempotency key for O(1) duplicate detection.
 */
public class InMemoryPaymentRepository implements PaymentRepository {

    private final ConcurrentHashMap<String, Payment> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Payment> byIdempotencyKey = new ConcurrentHashMap<>();

    @Override
    public void save(Payment payment) {
        byId.put(payment.getId(), payment);
        byIdempotencyKey.put(payment.getIdempotencyKey(), payment);
    }

    @Override
    public Payment findByIdempotencyKey(String idempotencyKey) {
        return byIdempotencyKey.get(idempotencyKey);
    }
}
