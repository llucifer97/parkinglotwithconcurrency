package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Adapter (stub) for external payment processors such as Stripe, Razorpay, or PayU.
 *
 * <p><b>Design pattern — Adapter:</b> In production each payment provider has its own
 * SDK, authentication scheme, request/response shape, and error codes. This class is
 * the adapter that hides all of those provider-specific details behind the uniform
 * {@link PaymentGateway} interface. The rest of the system never sees a Stripe
 * {@code Charge} object or a Razorpay {@code Payment} response — it only sees
 * a {@link PaymentResult}, which this adapter constructs after translating the
 * provider's native types.
 *
 * <p><b>Current state (stub):</b> The class simulates a successful gateway response
 * with a randomly generated transaction id so that the checkout flow can be developed
 * and tested end-to-end without a live network dependency. Swapping this stub for a
 * real HTTP implementation requires changing only this class.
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
        // Simulated response — replace with an actual HTTP call in production.
        // The "ext-" prefix distinguishes external gateway transactions from cash
        // transactions ("cash-") in audit logs and settlement reports.
        // Hyphens are stripped from the UUID to produce a compact, URL-safe token
        // that mirrors the alphanumeric format most payment providers use for txn ids.
        String txnId = "ext-" + UUID.randomUUID().toString().replace("-", "");
        return PaymentResult.success(txnId);
    }
}
