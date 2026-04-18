package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Adapter pattern — uniform interface over diverse payment processors.
 *
 * <p><b>Design pattern — Adapter (also: Port in Ports-and-Adapters / Hexagonal Architecture):</b>
 * Each concrete implementation adapts one specific payment provider (cash desk, Stripe,
 * Razorpay, PayU, …) to this single interface. The rest of the system — checkout service,
 * ticket processing, receipt generation — depends only on this interface and is therefore
 * completely decoupled from any provider's SDK, HTTP contract, or error model.
 * Adding a new payment channel means writing one new class; no existing code changes.
 *
 * <p><b>Idempotency contract:</b> Implementations must guarantee that two calls with the
 * same {@code idempotencyKey} return an equivalent result without double-charging the
 * customer. This is critical for safe retry logic on network failures.
 *
 * <p><b>Extension:</b> To integrate Stripe or Razorpay, create a class that implements
 * this interface, construct the provider's HTTP request inside {@link #charge}, and
 * translate the response to a {@link PaymentResult}. Wire the new class into the
 * application context; no further changes are needed.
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
