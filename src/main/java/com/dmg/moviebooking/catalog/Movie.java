package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movie")
@Getter
@Setter
@NoArgsConstructor
public class Movie extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private int durationMinutes;

    private String language;

    private String genre;

    /** Certification, e.g. "U", "UA", "A". */
    private String rating;

    public Movie(String title, int durationMinutes, String language, String genre, String rating) {
        this.title = title;
        this.durationMinutes = durationMinutes;
        this.language = language;
        this.genre = genre;
        this.rating = rating;
    }
}
