package org.example.parkinglot.model;

/**
 * Supported payment channels for settling a parking fee.
 *
 * <p>Each constant maps to a concrete {@link org.example.parkinglot.gateway.PaymentGateway}
 * implementation selected at runtime by {@link org.example.parkinglot.service.PaymentService}.
 * The idempotency key stored on a {@link Payment} is typically derived from the
 * ticket id combined with this method, so retries on the same channel are safely
 * deduplicated while a retry on a different channel is treated as a new attempt.
 */
public enum PaymentMethod {
    CASH,
    CARD,
    UPI
}
