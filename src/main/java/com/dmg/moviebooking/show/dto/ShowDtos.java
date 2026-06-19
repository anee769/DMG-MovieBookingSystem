package com.dmg.moviebooking.show.dto;

import com.dmg.moviebooking.catalog.SeatCategory;
import com.dmg.moviebooking.show.ShowSeat;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ShowDtos {

    private ShowDtos() {
    }

    public record ShowRequest(@NotNull Long movieId,
                              @NotNull Long screenId,
                              @NotNull @Future LocalDateTime startTime,
                              @NotNull @Positive BigDecimal basePrice,
                              Long refundPolicyId) {
    }

    public record ShowResponse(Long id, String movieTitle, String screenName, String theaterName,
                               String cityName, LocalDateTime startTime, LocalDateTime endTime,
                               BigDecimal basePrice, long availableSeats, long totalSeats) {
    }

    public record ShowSeatResponse(Long showSeatId, String rowLabel, int seatNumber,
                                   SeatCategory category, BigDecimal price, ShowSeat.Status status) {
    }

    public record SeatMapResponse(Long showId, String movieTitle, LocalDateTime startTime,
                                  List<ShowSeatResponse> seats) {
    }
}
