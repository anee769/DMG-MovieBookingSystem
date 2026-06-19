package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.common.BaseEntity;
import com.dmg.moviebooking.show.Show;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A time-bound reservation of one or more show seats by a customer. While a
 * hold is ACTIVE the underlying {@code ShowSeat}s are in HELD status. The hold
 * is consumed when a booking confirms, or released (EXPIRED) by the sweeper
 * once {@code expiresAt} passes.
 */
@Entity
@Table(name = "seat_hold")
@Getter
@Setter
@NoArgsConstructor
public class SeatHold extends BaseEntity {

    public enum Status {
        ACTIVE,
        CONSUMED,
        EXPIRED,
        CANCELLED
    }

    @Column(nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "seat_hold_seats", joinColumns = @JoinColumn(name = "hold_id"))
    @Column(name = "show_seat_id", nullable = false)
    private Set<Long> showSeatIds = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.ACTIVE;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    public SeatHold(Long userId, Show show, Set<Long> showSeatIds, BigDecimal subtotal,
                    Instant expiresAt) {
        this.userId = userId;
        this.show = show;
        this.showSeatIds = new LinkedHashSet<>(showSeatIds);
        this.subtotal = subtotal;
        this.expiresAt = expiresAt;
        this.status = Status.ACTIVE;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public boolean isExpired(Instant now) {
        return now.isAfter(expiresAt);
    }
}
