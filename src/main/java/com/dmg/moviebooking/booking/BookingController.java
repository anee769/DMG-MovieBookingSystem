package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.dto.BookingDtos.BookingResponse;
import com.dmg.moviebooking.booking.dto.BookingDtos.ConfirmRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldResponse;
import com.dmg.moviebooking.security.AppUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Customer booking flow: hold seats, confirm (pay), cancel, and view history.
 */
@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/holds")
    @Operation(summary = "Hold selected seats for a time-bound window")
    public ResponseEntity<HoldResponse> hold(@AuthenticationPrincipal AppUserPrincipal user,
                                             @Valid @RequestBody HoldRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createHold(user.getUserId(), req));
    }

    @PostMapping("/confirm")
    @Operation(summary = "Confirm a hold: charge payment and book the seats")
    public ResponseEntity<BookingResponse> confirm(@AuthenticationPrincipal AppUserPrincipal user,
                                                   @Valid @RequestBody ConfirmRequest req) {
        BookingResponse booking = bookingService.confirm(user.getUserId(), req);
        HttpStatus status = booking.status() == Booking.Status.CONFIRMED
                ? HttpStatus.CREATED
                : HttpStatus.PAYMENT_REQUIRED; // 402 when the charge was declined
        return ResponseEntity.status(status).body(booking);
    }

    @PostMapping("/{bookingId}/cancel")
    @Operation(summary = "Cancel a confirmed booking and trigger a policy-based refund")
    public BookingResponse cancel(@AuthenticationPrincipal AppUserPrincipal user,
                                  @PathVariable Long bookingId) {
        return bookingService.cancel(user.getUserId(), bookingId);
    }

    @GetMapping
    @Operation(summary = "List the current user's bookings")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal AppUserPrincipal user) {
        return bookingService.myBookings(user.getUserId());
    }

    @GetMapping("/{bookingId}")
    public BookingResponse getBooking(@AuthenticationPrincipal AppUserPrincipal user,
                                      @PathVariable Long bookingId) {
        return bookingService.getBooking(user.getUserId(), bookingId);
    }
}
