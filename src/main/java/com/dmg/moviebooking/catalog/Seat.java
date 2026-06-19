package com.dmg.moviebooking.catalog;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A physical seat in a screen. The combination of (screen, row, number) is
 * unique. Per-show availability lives on {@code ShowSeat}, not here.
 */
@Entity
@Table(name = "seat", uniqueConstraints =
        @UniqueConstraint(name = "ux_seat_screen_row_num",
                columnNames = {"screen_id", "row_label", "seat_number"}))
@Getter
@Setter
@NoArgsConstructor
public class Seat extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "row_label", nullable = false, length = 8)
    private String rowLabel;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SeatCategory category;

    public Seat(String rowLabel, int seatNumber, SeatCategory category) {
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.category = category;
    }

    public String label() {
        return rowLabel + seatNumber;
    }
}
