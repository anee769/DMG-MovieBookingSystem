package com.dmg.moviebooking.refund;

import com.dmg.moviebooking.booking.Booking;
import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The outcome of cancelling a booking: how much was refunded and at what
 * policy percentage. A zero-amount refund is still recorded (e.g. cancelled
 * too close to showtime).
 */
@Entity
@Table(name = "refund")
@Getter
@Setter
@NoArgsConstructor
public class Refund extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(nullable = false)
    private Instant processedAt;

    private String policyName;

    public Refund(Booking booking, BigDecimal amount, BigDecimal percentage, String policyName) {
        this.booking = booking;
        this.amount = amount;
        this.percentage = percentage;
        this.policyName = policyName;
        this.processedAt = Instant.now();
    }
}
