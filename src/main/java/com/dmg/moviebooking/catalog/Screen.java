package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * An auditorium within a theater. Owns its physical seat layout.
 */
@Entity
@Table(name = "screen")
@Getter
@Setter
@NoArgsConstructor
public class Screen extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "theater_id", nullable = false)
    private Theater theater;

    @OneToMany(mappedBy = "screen", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Seat> seats = new ArrayList<>();

    public Screen(String name, Theater theater) {
        this.name = name;
        this.theater = theater;
    }

    public void addSeat(Seat seat) {
        seat.setScreen(this);
        this.seats.add(seat);
    }
}
