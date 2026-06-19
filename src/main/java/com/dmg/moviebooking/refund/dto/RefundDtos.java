package com.dmg.moviebooking.refund.dto;

import com.dmg.moviebooking.refund.Refund;
import com.dmg.moviebooking.refund.RefundPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class RefundDtos {

    private RefundDtos() {
    }

    public record RefundPolicyRequest(@NotBlank String name,
                                      @NotEmpty @Valid List<RuleSpec> rules) {
    }

    public record RuleSpec(@Min(0) int minHoursBeforeShow,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal refundPercentage) {
    }

    public record RefundPolicyResponse(Long id, String name, List<RuleSpec> rules) {
        public static RefundPolicyResponse from(RefundPolicy p) {
            List<RuleSpec> rules = p.getRules().stream()
                    .map(r -> new RuleSpec(r.getMinHoursBeforeShow(), r.getRefundPercentage()))
                    .toList();
            return new RefundPolicyResponse(p.getId(), p.getName(), rules);
        }
    }

    public record RefundResponse(Long id, Long bookingId, BigDecimal amount, BigDecimal percentage,
                                 String policyName, Instant processedAt) {
        public static RefundResponse from(Refund r) {
            return new RefundResponse(r.getId(), r.getBooking().getId(), r.getAmount(),
                    r.getPercentage(), r.getPolicyName(), r.getProcessedAt());
        }
    }
}
