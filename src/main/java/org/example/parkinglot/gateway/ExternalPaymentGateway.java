package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Stub implementation of {@link PaymentGateway} representing an external payment
 * processor (e.g. Stripe, Razorpay, PayU).
 *
 * <p>In production this class would construct an HTTPS request to the processor's
 * REST API, handle network timeouts, parse the response body, and translate
 * provider-specific error codes into {@link PaymentResult} values.
 * For now it simulates a successful response with a randomly generated transaction id
 * so that the rest of the system can be developed and tested end-to-end without
 * a live gateway dependency.
 *
 * <p><b>TODO (production):</b> Replace the body of {@link #charge} with an HTTP client
 * call (e.g. {@code java.net.http.HttpClient} or Apache HttpClient), add retry logic
 * with exponential back-off, and map HTTP 4xx/5xx responses to
 * {@link PaymentResult#failure(String)}.
 */
public class ExternalPaymentGateway implements PaymentGateway {

    /**
     * Simulates charging the customer via an external payment processor.
     *
     * <p>In production this would make an HTTP call to the gateway's charge endpoint,
     * passing the amount, payment method token, and idempotencyKey as the request body.
     * The idempotencyKey prevents double-charges on retried calls.
     *
     * @param amount         the amount to charge
     * @param method         the payment method (CARD, UPI, etc.)
     * @param idempotencyKey deduplification key supplied by the caller
     * @return a successful {@link PaymentResult} with a random transaction id
     */
    @Override
    public PaymentResult charge(BigDecimal amount, PaymentMethod method, String idempotencyKey) {
        // Simulated response — replace with actual HTTP call in production.
        String txnId = "ext-" + UUID.randomUUID().toString().replace("-", "");
        return PaymentResult.success(txnId);
    }
}
