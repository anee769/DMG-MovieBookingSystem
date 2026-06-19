package com.dmg.moviebooking.show;

import com.dmg.moviebooking.catalog.Seat;
import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * The bookable unit: one physical seat for one show. This is the row that
 * concurrent bookings contend over. Two independent guards protect it:
 * <ul>
 *   <li>a pessimistic write lock taken when holding/booking, so only one
 *       transaction can transition a seat at a time;</li>
 *   <li>an {@code @Version} optimistic check as a safety net.</li>
 * </ul>
 */
@Entity
@Table(name = "show_seat", uniqueConstraints =
        @UniqueConstraint(name = "ux_show_seat", columnNames = {"show_id", "seat_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ShowSeat extends BaseEntity {

    public enum Status {
        AVAILABLE,
        HELD,
        BOOKED
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.AVAILABLE;

    /** Price locked in at show creation from the base price + pricing tiers. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Version
    private long version;

    public ShowSeat(Show show, Seat seat, BigDecimal price) {
        this.show = show;
        this.seat = seat;
        this.price = price;
        this.status = Status.AVAILABLE;
    }

    public boolean isAvailable() {
        return status == Status.AVAILABLE;
    }
}
