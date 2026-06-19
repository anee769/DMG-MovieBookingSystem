package com.dmg.moviebooking.refund;

import com.dmg.moviebooking.refund.RefundPolicy.RefundRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RefundPolicyTest {

    private RefundPolicy standardPolicy() {
        RefundPolicy p = new RefundPolicy("STANDARD");
        p.getRules().add(new RefundRule(48, new BigDecimal("100")));
        p.getRules().add(new RefundRule(24, new BigDecimal("50")));
        p.getRules().add(new RefundRule(0, new BigDecimal("0")));
        return p;
    }

    @Test
    void fullRefundWellBeforeShow() {
        assertThat(standardPolicy().refundPercentageFor(72)).isEqualByComparingTo("100");
    }

    @Test
    void picksHighestMatchingBand() {
        // 30h out -> the 24h band (50%), not the 48h band.
        assertThat(standardPolicy().refundPercentageFor(30)).isEqualByComparingTo("50");
    }

    @Test
    void exactBoundaryIsInclusive() {
        assertThat(standardPolicy().refundPercentageFor(48)).isEqualByComparingTo("100");
        assertThat(standardPolicy().refundPercentageFor(24)).isEqualByComparingTo("50");
    }

    @Test
    void noRefundCloseToShow() {
        assertThat(standardPolicy().refundPercentageFor(5)).isEqualByComparingTo("0");
    }

    @Test
    void emptyPolicyRefundsNothing() {
        assertThat(new RefundPolicy("EMPTY").refundPercentageFor(100)).isEqualByComparingTo("0");
    }
}
