package com.dmg.moviebooking.booking.dto;

import com.dmg.moviebooking.booking.Booking;
import com.dmg.moviebooking.booking.BookingSeat;
import com.dmg.moviebooking.booking.SeatHold;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BookingDtos {

    private BookingDtos() {
    }

    // ---- Requests ----

    public record HoldRequest(@NotNull Long showId,
                              @NotEmpty List<Long> showSeatIds) {
    }

    public record ConfirmRequest(@NotNull Long holdId,
                                 String discountCode,
                                 @NotNull String paymentMethod) {
    }

    // ---- Responses ----

    public record SeatLine(Long showSeatId, String seatLabel, BigDecimal price) {
    }

    public record HoldResponse(Long holdId, Long showId, List<Long> showSeatIds,
                               BigDecimal subtotal, Instant expiresAt) {
        public static HoldResponse from(SeatHold h) {
            return new HoldResponse(h.getId(), h.getShow().getId(),
                    List.copyOf(h.getShowSeatIds()), h.getSubtotal(), h.getExpiresAt());
        }
    }

    public record BookingResponse(Long id, Long showId, String movieTitle, String startTime,
                                  Booking.Status status, List<SeatLine> seats, BigDecimal subtotal,
                                  String discountCode, BigDecimal discountAmount, BigDecimal total,
                                  String paymentStatus, BigDecimal refundAmount) {

        public static BookingResponse of(Booking b, String paymentStatus, BigDecimal refundAmount) {
            List<SeatLine> lines = b.getSeats().stream()
                    .map(BookingResponse::toLine)
                    .toList();
            return new BookingResponse(
                    b.getId(),
                    b.getShow().getId(),
                    b.getShow().getMovie().getTitle(),
                    b.getShow().getStartTime().toString(),
                    b.getStatus(),
                    lines,
                    b.getSubtotal(),
                    b.getDiscountCode(),
                    b.getDiscountAmount(),
                    b.getTotalAmount(),
                    paymentStatus,
                    refundAmount);
        }

        private static SeatLine toLine(BookingSeat s) {
            return new SeatLine(s.getShowSeatId(), s.getSeatLabel(), s.getPrice());
        }
    }
}
