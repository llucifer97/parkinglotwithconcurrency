package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Abstraction over an external payment processor.
 * Implementations are expected to be idempotent: two calls with the same
 * idempotencyKey must return an equivalent result without double-charging.
 */
public interface PaymentGateway {

    /**
     * Attempts to charge the given amount using the specified payment method.
     *
     * @param amount         the amount to charge (non-null, positive)
     * @param method         the payment method chosen by the customer
     * @param idempotencyKey caller-supplied key to deduplicate retried requests
     * @return a {@link PaymentResult} describing the outcome; never null
     */
    PaymentResult charge(BigDecimal amount, PaymentMethod method, String idempotencyKey);
}
