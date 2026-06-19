package com.dmg.moviebooking.catalog.dto;

import com.dmg.moviebooking.catalog.City;
import com.dmg.moviebooking.catalog.Movie;
import com.dmg.moviebooking.catalog.Screen;
import com.dmg.moviebooking.catalog.Seat;
import com.dmg.moviebooking.catalog.SeatCategory;
import com.dmg.moviebooking.catalog.Theater;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Request/response payloads for catalog management and browsing.
 */
public final class CatalogDtos {

    private CatalogDtos() {
    }

    // ---- Requests ----

    public record CityRequest(@NotBlank String name, @NotBlank String state) {
    }

    public record TheaterRequest(@NotBlank String name, String address,
                                 @NotNull Long cityId) {
    }

    public record MovieRequest(@NotBlank String title, @Positive int durationMinutes,
                               String language, String genre, String rating) {
    }

    /** A screen plus its seat layout, described row by row. */
    public record ScreenRequest(@NotBlank String name, @NotNull Long theaterId,
                                @NotEmpty @Valid List<RowSpec> rows) {
    }

    public record RowSpec(@NotBlank String rowLabel, @Min(1) int seats,
                          @NotNull SeatCategory category) {
    }

    // ---- Responses ----

    public record CityResponse(Long id, String name, String state) {
        public static CityResponse from(City c) {
            return new CityResponse(c.getId(), c.getName(), c.getState());
        }
    }

    public record TheaterResponse(Long id, String name, String address, Long cityId) {
        public static TheaterResponse from(Theater t) {
            return new TheaterResponse(t.getId(), t.getName(), t.getAddress(), t.getCity().getId());
        }
    }

    public record MovieResponse(Long id, String title, int durationMinutes, String language,
                                String genre, String rating) {
        public static MovieResponse from(Movie m) {
            return new MovieResponse(m.getId(), m.getTitle(), m.getDurationMinutes(),
                    m.getLanguage(), m.getGenre(), m.getRating());
        }
    }

    public record SeatResponse(Long id, String rowLabel, int seatNumber, SeatCategory category) {
        public static SeatResponse from(Seat s) {
            return new SeatResponse(s.getId(), s.getRowLabel(), s.getSeatNumber(), s.getCategory());
        }
    }

    public record ScreenResponse(Long id, String name, Long theaterId, int seatCount,
                                 List<SeatResponse> seats) {
        public static ScreenResponse from(Screen s) {
            List<SeatResponse> seats = s.getSeats().stream().map(SeatResponse::from).toList();
            return new ScreenResponse(s.getId(), s.getName(), s.getTheater().getId(),
                    seats.size(), seats);
        }
    }
}
