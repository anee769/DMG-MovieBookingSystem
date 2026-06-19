package com.dmg.moviebooking.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Stand-in for a real payment provider (real integration is out of scope).
 *
 * <p>Charges succeed by default. To exercise the payment-failure path
 * deterministically (in tests or demos), pass the method {@code "FAIL_TEST"}.
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final String FAIL_METHOD = "FAIL_TEST";

    @Override
    public Result charge(BigDecimal amount, String method) {
        if (FAIL_METHOD.equalsIgnoreCase(method)) {
            return Result.failed("Simulated payment failure");
        }
        if (amount == null || amount.signum() < 0) {
            return Result.failed("Invalid amount");
        }
        return Result.ok("TXN-" + UUID.randomUUID());
    }
}
