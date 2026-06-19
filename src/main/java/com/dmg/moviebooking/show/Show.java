package com.dmg.moviebooking.show;

import com.dmg.moviebooking.catalog.Movie;
import com.dmg.moviebooking.catalog.Screen;
import com.dmg.moviebooking.common.BaseEntity;
import com.dmg.moviebooking.refund.RefundPolicy;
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
import java.time.DayOfWeek;
import java.time.LocalDateTime;

/**
 * A scheduled screening of a movie in a screen at a given time, with a base
 * price. Per-seat availability and pricing are materialised as {@code ShowSeat}
 * rows when the show is created.
 */
@Entity
@Table(name = "show_event")
@Getter
@Setter
@NoArgsConstructor
public class Show extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    /** Refund policy applied to cancellations of bookings for this show. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_policy_id")
    private RefundPolicy refundPolicy;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    public Show(Movie movie, Screen screen, LocalDateTime startTime, LocalDateTime endTime,
                BigDecimal basePrice) {
        this.movie = movie;
        this.screen = screen;
        this.startTime = startTime;
        this.endTime = endTime;
        this.basePrice = basePrice;
    }

    /** Weekend pricing applies for Saturday/Sunday showtimes. */
    public boolean isWeekend() {
        DayOfWeek day = startTime.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
