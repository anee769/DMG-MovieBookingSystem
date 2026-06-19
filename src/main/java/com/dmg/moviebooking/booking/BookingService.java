package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.BookingRepositories.BookingRepository;
import com.dmg.moviebooking.booking.BookingRepositories.SeatHoldRepository;
import com.dmg.moviebooking.booking.dto.BookingDtos.BookingResponse;
import com.dmg.moviebooking.booking.dto.BookingDtos.ConfirmRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldResponse;
import com.dmg.moviebooking.common.exception.ApiExceptions.BadRequestException;
import com.dmg.moviebooking.common.exception.ApiExceptions.ConflictException;
import com.dmg.moviebooking.common.exception.ApiExceptions.ForbiddenException;
import com.dmg.moviebooking.common.exception.ApiExceptions.NotFoundException;
import com.dmg.moviebooking.common.exception.ApiExceptions.SeatUnavailableException;
import com.dmg.moviebooking.notification.NotificationEvents.BookingCancelled;
import com.dmg.moviebooking.notification.NotificationEvents.BookingConfirmed;
import com.dmg.moviebooking.payment.Payment;
import com.dmg.moviebooking.payment.PaymentRepository;
import com.dmg.moviebooking.payment.PaymentService;
import com.dmg.moviebooking.pricing.DiscountService;
import com.dmg.moviebooking.refund.Refund;
import com.dmg.moviebooking.refund.RefundRepositories.RefundRepository;
import com.dmg.moviebooking.refund.RefundService;
import com.dmg.moviebooking.show.Show;
import com.dmg.moviebooking.show.ShowSeat;
import com.dmg.moviebooking.show.ShowRepositories.ShowSeatRepository;
import com.dmg.moviebooking.show.ShowService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Booking orchestration and the system's concurrency-control core.
 *
 * <p><b>Why double-allocation cannot happen:</b> every state transition of a
 * {@link ShowSeat} (AVAILABLE→HELD, HELD→BOOKED, *→AVAILABLE) is performed only
 * after acquiring a {@code PESSIMISTIC_WRITE} lock on the seat rows via
 * {@link ShowSeatRepository#lockSeats}. Two concurrent requests for the same
 * seat serialize on that row lock; the loser sees the seat already HELD/BOOKED
 * and is rejected with {@link SeatUnavailableException}. Locking in a
 * deterministic id order prevents deadlocks when seat sets overlap.
 */
@Service
public class BookingService {

    private final ShowSeatRepository showSeatRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentService paymentService;
    private final RefundService refundService;
    private final DiscountService discountService;
    private final ShowService showService;
    private final ApplicationEventPublisher events;
    private final long holdTtlMinutes;

    public BookingService(ShowSeatRepository showSeatRepository,
                          SeatHoldRepository seatHoldRepository,
                          BookingRepository bookingRepository,
                          PaymentRepository paymentRepository,
                          RefundRepository refundRepository,
                          PaymentService paymentService,
                          RefundService refundService,
                          DiscountService discountService,
                          ShowService showService,
                          ApplicationEventPublisher events,
                          @Value("${app.booking.hold-ttl-minutes}") long holdTtlMinutes) {
        this.showSeatRepository = showSeatRepository;
        this.seatHoldRepository = seatHoldRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.paymentService = paymentService;
        this.refundService = refundService;
        this.discountService = discountService;
        this.showService = showService;
        this.events = events;
        this.holdTtlMinutes = holdTtlMinutes;
    }

    // ----------------------------------------------------------------------
    // Step 1: place a time-bound hold on the selected seats.
    // ----------------------------------------------------------------------

    @Transactional
    public HoldResponse createHold(Long userId, HoldRequest req) {
        // Reclaim any seats whose holds expired but haven't been swept yet, so
        // they are immediately bookable again.
        releaseExpiredHolds();

        List<Long> seatIds = distinctSorted(req.showSeatIds());
        Show show = showService.requireShow(req.showId());

        List<ShowSeat> seats = showSeatRepository.lockSeats(req.showId(), seatIds);
        if (seats.size() != seatIds.size()) {
            throw new NotFoundException("One or more seats do not belong to show " + req.showId());
        }

        List<ShowSeat> unavailable = seats.stream().filter(s -> !s.isAvailable()).toList();
        if (!unavailable.isEmpty()) {
            throw new SeatUnavailableException("Seats no longer available: "
                    + unavailable.stream().map(s -> s.getSeat().label()).toList());
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        Set<Long> heldIds = new LinkedHashSet<>();
        for (ShowSeat seat : seats) {
            seat.setStatus(ShowSeat.Status.HELD);
            subtotal = subtotal.add(seat.getPrice());
            heldIds.add(seat.getId());
        }

        Instant expiresAt = Instant.now().plus(Duration.ofMinutes(holdTtlMinutes));
        SeatHold hold = seatHoldRepository.save(
                new SeatHold(userId, show, heldIds, subtotal, expiresAt));
        return HoldResponse.from(hold);
    }

    // ----------------------------------------------------------------------
    // Step 2: confirm — charge payment and book the held seats.
    // ----------------------------------------------------------------------

    @Transactional
    public BookingResponse confirm(Long userId, ConfirmRequest req) {
        SeatHold hold = seatHoldRepository.findById(req.holdId())
                .orElseThrow(() -> new NotFoundException("Hold not found: " + req.holdId()));
        if (!hold.getUserId().equals(userId)) {
            throw new ForbiddenException("Hold does not belong to the current user");
        }
        if (!hold.isActive()) {
            throw new ConflictException("Hold is no longer active (status " + hold.getStatus() + ")");
        }
        if (hold.isExpired(Instant.now())) {
            releaseHold(hold);
            throw new ConflictException("Hold has expired; please re-select seats");
        }

        List<Long> seatIds = distinctSorted(hold.getShowSeatIds().stream().toList());
        List<ShowSeat> seats = showSeatRepository.lockSeats(hold.getShow().getId(), seatIds);
        // Defensive: the seats must still be HELD (they are, under the lock).
        if (seats.stream().anyMatch(s -> s.getStatus() != ShowSeat.Status.HELD)) {
            throw new SeatUnavailableException("Held seats changed state; please re-select");
        }

        BigDecimal subtotal = seats.stream()
                .map(ShowSeat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discountAmount = BigDecimal.ZERO;
        if (req.discountCode() != null && !req.discountCode().isBlank()) {
            discountAmount = discountService.redeem(req.discountCode(), subtotal);
        }
        BigDecimal total = subtotal.subtract(discountAmount);

        Booking booking = new Booking(userId, hold.getShow(), subtotal);
        booking.setDiscountCode(emptyToNull(req.discountCode()));
        booking.setDiscountAmount(discountAmount);
        booking.setTotalAmount(total);
        seats.forEach(s -> booking.addSeat(
                new BookingSeat(s.getId(), s.getSeat().label(), s.getPrice())));
        bookingRepository.save(booking);

        Payment payment = paymentService.charge(booking, req.paymentMethod());

        if (payment.getStatus() != Payment.Status.SUCCESS) {
            // Payment declined: release seats and record the failed booking.
            // No exception is thrown so these records persist (commit).
            seats.forEach(s -> s.setStatus(ShowSeat.Status.AVAILABLE));
            booking.setStatus(Booking.Status.FAILED);
            hold.setStatus(SeatHold.Status.CANCELLED);
            return BookingResponse.of(booking, payment.getStatus().name(), null);
        }

        seats.forEach(s -> s.setStatus(ShowSeat.Status.BOOKED));
        booking.setStatus(Booking.Status.CONFIRMED);
        hold.setStatus(SeatHold.Status.CONSUMED);

        Show show = booking.getShow();
        events.publishEvent(new BookingConfirmed(userId, booking.getId(),
                show.getMovie().getTitle(), show.getStartTime().toString(),
                booking.getSeats().stream().map(BookingSeat::getSeatLabel).toList().toString(),
                total.toPlainString()));

        return BookingResponse.of(booking, payment.getStatus().name(), null);
    }

    // ----------------------------------------------------------------------
    // Step 3: cancel a confirmed booking and process a policy-based refund.
    // ----------------------------------------------------------------------

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found: " + bookingId));
        if (!booking.getUserId().equals(userId)) {
            throw new ForbiddenException("Booking does not belong to the current user");
        }
        if (booking.getStatus() != Booking.Status.CONFIRMED) {
            throw new ConflictException("Only confirmed bookings can be cancelled (status "
                    + booking.getStatus() + ")");
        }
        if (!booking.getShow().getStartTime().isAfter(LocalDateTime.now())) {
            throw new ConflictException("Cannot cancel after the show has started");
        }

        List<Long> seatIds = distinctSorted(
                booking.getSeats().stream().map(BookingSeat::getShowSeatId).toList());
        List<ShowSeat> seats = showSeatRepository.lockSeats(booking.getShow().getId(), seatIds);
        seats.forEach(s -> s.setStatus(ShowSeat.Status.AVAILABLE));

        Refund refund = refundService.processCancellation(booking);
        paymentService.markRefunded(bookingId);
        booking.setStatus(Booking.Status.CANCELLED);

        events.publishEvent(new BookingCancelled(userId, booking.getId(),
                booking.getShow().getMovie().getTitle(), refund.getAmount().toPlainString()));

        return BookingResponse.of(booking, Payment.Status.REFUNDED.name(), refund.getAmount());
    }

    // ----------------------------------------------------------------------
    // Booking history
    // ----------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found: " + bookingId));
        if (!booking.getUserId().equals(userId)) {
            throw new ForbiddenException("Booking does not belong to the current user");
        }
        return toResponse(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        String paymentStatus = paymentRepository.findByBookingId(booking.getId())
                .map(p -> p.getStatus().name()).orElse(null);
        BigDecimal refundAmount = refundRepository.findByBookingId(booking.getId())
                .map(Refund::getAmount).orElse(null);
        return BookingResponse.of(booking, paymentStatus, refundAmount);
    }

    // ----------------------------------------------------------------------
    // Hold expiry — invoked by the scheduler and lazily before new holds.
    // ----------------------------------------------------------------------

    @Transactional
    public int releaseExpiredHolds() {
        List<SeatHold> expired = seatHoldRepository
                .findByStatusAndExpiresAtBefore(SeatHold.Status.ACTIVE, Instant.now());
        for (SeatHold hold : expired) {
            releaseHold(hold);
        }
        return expired.size();
    }

    /** Release a single hold's seats (only those still HELD) and mark it EXPIRED. */
    private void releaseHold(SeatHold hold) {
        List<Long> seatIds = distinctSorted(hold.getShowSeatIds().stream().toList());
        List<ShowSeat> seats = showSeatRepository.lockSeats(hold.getShow().getId(), seatIds);
        seats.stream()
                .filter(s -> s.getStatus() == ShowSeat.Status.HELD)
                .forEach(s -> s.setStatus(ShowSeat.Status.AVAILABLE));
        hold.setStatus(SeatHold.Status.EXPIRED);
    }

    private List<Long> distinctSorted(List<Long> ids) {
        return ids.stream().distinct().sorted().toList();
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
