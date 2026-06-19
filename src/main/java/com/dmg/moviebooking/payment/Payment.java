package com.dmg.moviebooking.payment;

import com.dmg.moviebooking.booking.Booking;
import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Payment record for a booking. The gateway itself is mocked (see
 * {@code PaymentGateway}); this captures the outcome and a reference.
 */
@Entity
@Table(name = "payment")
@Getter
@Setter
@NoArgsConstructor
public class Payment extends BaseEntity {

    public enum Status {
        PENDING,
        SUCCESS,
        FAILED,
        REFUNDED
    }

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.PENDING;

    @Column(length = 32)
    private String method;

    @Column(length = 64)
    private String transactionRef;

    private Instant paidAt;

    public Payment(Booking booking, BigDecimal amount, String method) {
        this.booking = booking;
        this.amount = amount;
        this.method = method;
        this.status = Status.PENDING;
    }
}
