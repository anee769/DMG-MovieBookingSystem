package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.dto.BookingDtos.BookingResponse;
import com.dmg.moviebooking.booking.dto.BookingDtos.ConfirmRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldResponse;
import com.dmg.moviebooking.show.ShowRepositories.ShowSeatRepository;
import com.dmg.moviebooking.show.ShowSeat;
import com.dmg.moviebooking.support.AbstractIntegrationTest;
import com.dmg.moviebooking.support.TestDataFactory;
import com.dmg.moviebooking.support.TestDataFactory.ShowFixture;
import com.dmg.moviebooking.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the central guarantee: when many users race for the same seat, exactly
 * one booking succeeds and the seat is never double-allocated.
 */
class BookingConcurrencyIT extends AbstractIntegrationTest {

    @Autowired BookingService bookingService;
    @Autowired TestDataFactory factory;
    @Autowired ShowSeatRepository showSeatRepository;

    @Test
    void onlyOneBookingWinsTheSameSeat() throws Exception {
        int contenders = 16;
        ShowFixture show = factory.createShow(1, 1, new BigDecimal("100"), 10); // single seat
        Long seatId = show.showSeatIds().get(0);

        List<User> users = java.util.stream.IntStream.range(0, contenders)
                .mapToObj(i -> factory.createCustomer())
                .toList();

        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger confirmed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        List<Future<?>> futures = users.stream().<Future<?>>map(user -> pool.submit(() -> {
            try {
                start.await();
                HoldResponse hold = bookingService.createHold(user.getId(),
                        new HoldRequest(show.showId(), List.of(seatId)));
                BookingResponse booking = bookingService.confirm(user.getId(),
                        new ConfirmRequest(hold.holdId(), null, "CARD"));
                if (booking.status() == Booking.Status.CONFIRMED) {
                    confirmed.incrementAndGet();
                }
            } catch (Exception expected) {
                // Losers fail fast: seat already held/booked (or a lock conflict).
                rejected.incrementAndGet();
            }
        })).toList();

        start.countDown(); // fire all threads at once
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(confirmed.get()).as("exactly one booking confirmed").isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(contenders - 1);

        ShowSeat seat = showSeatRepository.findById(seatId).orElseThrow();
        assertThat(seat.getStatus()).isEqualTo(ShowSeat.Status.BOOKED);
    }
}
