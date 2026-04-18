package org.example.parkinglot.gateway;

import org.example.parkinglot.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Adapter for in-person cash collection.
 *
 * <p><b>Design pattern — Adapter:</b> This class adapts the physical act of
 * accepting cash to the {@link PaymentGateway} interface so that the checkout
 * service can handle cash and card/UPI payments through the same code path.
 *
 * <p>Cash collection is handled entirely by the parking attendant before this
 * method is called — the attendant verifies the notes and gives change in person.
 * By the time {@link #charge} is invoked the money has already changed hands,
 * so there is no network call to make and no reason the charge can ever fail
 * from the system's perspective. Returning success unconditionally is therefore
 * correct, not an optimistic shortcut.
 *
 * <p>Prefixing the transaction id with "cash-" distinguishes cash receipts from
 * digital transactions in audit logs and settlement reports without requiring
 * a separate database column.
 */
public class CashPaymentGateway implements PaymentGateway {

    @Override
    public PaymentResult charge(BigDecimal amount, PaymentMethod method, String idempotencyKey) {
        // Cash is verified by the attendant before this call is reached;
        // the payment is already complete, so success is always the correct result.
        return PaymentResult.success("cash-" + idempotencyKey);
    }
}
