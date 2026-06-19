package com.dmg.moviebooking.payment;

import java.math.BigDecimal;

/**
 * Abstraction over an external payment provider. Kept as an interface so the
 * mock can be swapped for a real gateway without touching booking logic.
 */
public interface PaymentGateway {

    record Result(boolean success, String transactionRef, String failureReason) {
        public static Result ok(String ref) {
            return new Result(true, ref, null);
        }

        public static Result failed(String reason) {
            return new Result(false, null, reason);
        }
    }

    Result charge(BigDecimal amount, String method);
}
