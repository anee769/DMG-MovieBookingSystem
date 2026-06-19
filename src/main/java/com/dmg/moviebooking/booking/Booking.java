package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.common.BaseEntity;
import com.dmg.moviebooking.show.Show;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * A customer's booking of one or more seats for a show. Lifecycle:
 * {@code PENDING -> CONFIRMED} (on payment success) or {@code -> FAILED}
 * (payment declined), and {@code CONFIRMED -> CANCELLED} (on cancellation).
 */
@Entity
@Table(name = "booking")
@Getter
@Setter
@NoArgsConstructor
public class Booking extends BaseEntity {

    public enum Status {
        PENDING,
        CONFIRMED,
        CANCELLED,
        FAILED
    }

    @Column(nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.PENDING;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingSeat> seats = new ArrayList<>();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(length = 40)
    private String discountCode;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** Guards against sending more than one reminder per booking. */
    @Column(nullable = false)
    private boolean reminderSent = false;

    public Booking(Long userId, Show show, BigDecimal subtotal) {
        this.userId = userId;
        this.show = show;
        this.subtotal = subtotal;
        this.status = Status.PENDING;
    }

    public void addSeat(BookingSeat seat) {
        seat.setBooking(this);
        this.seats.add(seat);
    }
}
