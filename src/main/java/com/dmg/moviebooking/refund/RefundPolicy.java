package com.dmg.moviebooking.refund;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Admin-configurable refund policy: a set of time-banded rules. On cancellation
 * the refund percentage is the one for the highest {@code minHoursBeforeShow}
 * band that the cancellation still satisfies.
 *
 * <p>Example bands: {@code >=48h -> 100%}, {@code >=24h -> 50%}, {@code >=0h -> 0%}.
 */
@Entity
@Table(name = "refund_policy")
@Getter
@Setter
@NoArgsConstructor
public class RefundPolicy extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "refund_policy_rule", joinColumns = @JoinColumn(name = "policy_id"))
    private List<RefundRule> rules = new ArrayList<>();

    public RefundPolicy(String name) {
        this.name = name;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class RefundRule {
        @Column(name = "min_hours_before_show", nullable = false)
        private int minHoursBeforeShow;

        @Column(name = "refund_percentage", nullable = false, precision = 5, scale = 2)
        private BigDecimal refundPercentage;

        public RefundRule(int minHoursBeforeShow, BigDecimal refundPercentage) {
            this.minHoursBeforeShow = minHoursBeforeShow;
            this.refundPercentage = refundPercentage;
        }
    }

    /**
     * Refund percentage applicable when cancelling {@code hoursBeforeShow} hours
     * ahead. Returns 0 if no band matches (e.g. after the show started).
     */
    public BigDecimal refundPercentageFor(long hoursBeforeShow) {
        return rules.stream()
                .filter(r -> hoursBeforeShow >= r.getMinHoursBeforeShow())
                .max(Comparator.comparingInt(RefundRule::getMinHoursBeforeShow))
                .map(RefundRule::getRefundPercentage)
                .orElse(BigDecimal.ZERO);
    }
}
