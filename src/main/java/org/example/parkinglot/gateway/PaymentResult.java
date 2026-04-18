package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentStatus;

/**
 * Immutable value object carrying the outcome of a single payment charge attempt.
 *
 * <p><b>Role — Value Object:</b> This class is a plain data carrier with no identity
 * beyond its field values. It is immutable (all fields are final) so it can be passed
 * across threads and layers without defensive copies.
 *
 * <p><b>Role — Anti-corruption layer:</b> By wrapping the outcome in this class rather
 * than returning provider-specific objects (e.g. a Stripe {@code Charge} or Razorpay
 * {@code Payment}), the gateway adapters prevent provider SDK types from leaking into
 * the service and domain layers. If the provider changes, only the adapter class changes;
 * all callers continue to work against {@code PaymentResult}.
 *
 * <p><b>Factory methods vs. constructor:</b> The static factories {@link #success} and
 * {@link #failure} enforce the invariant that a successful result always has a transaction
 * id and no error message, and a failed result always has an error message and no
 * transaction id. Using factories instead of the raw constructor makes invalid states
 * (e.g. both fields null, or both fields populated) impossible to construct accidentally.
 */
public class PaymentResult {

    private final PaymentStatus status;
    private final String gatewayTxnId;
    private final String errorMessage;

    public PaymentResult(PaymentStatus status, String gatewayTxnId, String errorMessage) {
        this.status = status;
        this.gatewayTxnId = gatewayTxnId;
        this.errorMessage = errorMessage;
    }

    /**
     * Factory method for a successful charge.
     * Callers should use this rather than the constructor to guarantee that
     * errorMessage is null and status is SUCCESS — keeping the two fields coherent.
     */
    public static PaymentResult success(String gatewayTxnId) {
        return new PaymentResult(PaymentStatus.SUCCESS, gatewayTxnId, null);
    }

    /**
     * Factory method for a failed charge.
     * Callers should use this rather than the constructor to guarantee that
     * gatewayTxnId is null (no transaction was created) and status is FAILED.
     */
    public static PaymentResult failure(String errorMessage) {
        return new PaymentResult(PaymentStatus.FAILED, null, errorMessage);
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getGatewayTxnId() {
        return gatewayTxnId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
