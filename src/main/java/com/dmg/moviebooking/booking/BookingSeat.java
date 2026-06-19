package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * A single seat captured on a booking. Stores a snapshot of the seat label and
 * price so the booking record is stable even if catalog/pricing later changes.
 */
@Entity
@Table(name = "booking_seat")
@Getter
@Setter
@NoArgsConstructor
public class BookingSeat extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    /** The ShowSeat that was booked (for traceability). */
    @Column(nullable = false)
    private Long showSeatId;

    @Column(nullable = false)
    private String seatLabel;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    public BookingSeat(Long showSeatId, String seatLabel, BigDecimal price) {
        this.showSeatId = showSeatId;
        this.seatLabel = seatLabel;
        this.price = price;
    }
}
