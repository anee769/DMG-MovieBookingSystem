package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.BookingRepositories.SeatHoldRepository;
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
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HoldExpiryIT extends AbstractIntegrationTest {

    @Autowired BookingService bookingService;
    @Autowired TestDataFactory factory;
    @Autowired SeatHoldRepository seatHoldRepository;
    @Autowired ShowSeatRepository showSeatRepository;

    @Test
    void expiredHoldReleasesSeats() {
        User user = factory.createCustomer();
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);
        List<Long> seats = show.showSeatIds();

        HoldResponse hold = bookingService.createHold(user.getId(),
                new HoldRequest(show.showId(), seats));
        assertThat(seatStatuses(seats)).containsOnly(ShowSeat.Status.HELD);

        // Force the hold to look expired, then run the sweep.
        SeatHold persisted = seatHoldRepository.findById(hold.holdId()).orElseThrow();
        persisted.setExpiresAt(Instant.now().minusSeconds(120));
        seatHoldRepository.save(persisted);

        int released = bookingService.releaseExpiredHolds();

        assertThat(released).isEqualTo(1);
        assertThat(seatStatuses(seats)).containsOnly(ShowSeat.Status.AVAILABLE);
        assertThat(seatHoldRepository.findById(hold.holdId()).orElseThrow().getStatus())
                .isEqualTo(SeatHold.Status.EXPIRED);
    }

    @Test
    void expiredSeatsCanBeRebookedByAnotherUser() {
        User first = factory.createCustomer();
        User second = factory.createCustomer();
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);
        List<Long> seats = show.showSeatIds();

        HoldResponse hold = bookingService.createHold(first.getId(),
                new HoldRequest(show.showId(), seats));

        SeatHold persisted = seatHoldRepository.findById(hold.holdId()).orElseThrow();
        persisted.setExpiresAt(Instant.now().minusSeconds(120));
        seatHoldRepository.save(persisted);

        // createHold lazily reclaims expired holds, so the second user can grab them.
        HoldResponse rebooked = bookingService.createHold(second.getId(),
                new HoldRequest(show.showId(), seats));
        assertThat(rebooked.showSeatIds()).containsExactlyInAnyOrderElementsOf(seats);
    }

    private List<ShowSeat.Status> seatStatuses(List<Long> seatIds) {
        return showSeatRepository.findAllById(seatIds).stream().map(ShowSeat::getStatus).toList();
    }
}
