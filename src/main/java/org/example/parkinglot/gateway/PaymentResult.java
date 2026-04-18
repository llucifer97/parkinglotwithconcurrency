package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentStatus;

/**
 * Holds the outcome returned by an external payment gateway after a charge attempt.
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

    public static PaymentResult success(String gatewayTxnId) {
        return new PaymentResult(PaymentStatus.SUCCESS, gatewayTxnId, null);
    }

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
