package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Payment gateway implementation for cash transactions.
 *
 * <p>Cash payments do not involve an external processor: the cashier collects
 * the money in person, so the charge is always considered successful.
 * The transaction id is prefixed with "cash-" for traceability in audit logs.
 */
public class CashPaymentGateway implements PaymentGateway {

    @Override
    public PaymentResult charge(BigDecimal amount, PaymentMethod method, String idempotencyKey) {
        return PaymentResult.success("cash-" + idempotencyKey);
    }
}
