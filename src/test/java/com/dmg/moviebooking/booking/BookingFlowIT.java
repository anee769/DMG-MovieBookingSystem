package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.dto.BookingDtos.BookingResponse;
import com.dmg.moviebooking.booking.dto.BookingDtos.ConfirmRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldRequest;
import com.dmg.moviebooking.booking.dto.BookingDtos.HoldResponse;
import com.dmg.moviebooking.payment.MockPaymentGateway;
import com.dmg.moviebooking.pricing.DiscountCode;
import com.dmg.moviebooking.pricing.PricingAdminService;
import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeRequest;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingFlowIT extends AbstractIntegrationTest {

    @Autowired BookingService bookingService;
    @Autowired TestDataFactory factory;
    @Autowired ShowSeatRepository showSeatRepository;
    @Autowired PricingAdminService pricingAdminService;

    @Test
    void holdConfirmBooksSeats() {
        User user = factory.createCustomer();
        ShowFixture show = factory.createShow(2, 5, new BigDecimal("100"), 10);
        List<Long> seats = show.showSeatIds().subList(0, 2);

        HoldResponse hold = bookingService.createHold(user.getId(),
                new HoldRequest(show.showId(), seats));
        assertThat(hold.subtotal()).isEqualByComparingTo("200");

        BookingResponse booking = bookingService.confirm(user.getId(),
                new ConfirmRequest(hold.holdId(), null, "CARD"));

        assertThat(booking.status()).isEqualTo(Booking.Status.CONFIRMED);
        assertThat(booking.total()).isEqualByComparingTo("200");
        assertThat(booking.paymentStatus()).isEqualTo("SUCCESS");
        assertThat(seatStatuses(seats)).containsOnly(ShowSeat.Status.BOOKED);
    }

    @Test
    void discountCodeReducesTotal() {
        pricingAdminService.createDiscount(new DiscountCodeRequest(
                "TEN", DiscountCode.DiscountType.PERCENTAGE, new BigDecimal("10"), null, null, null));
        User user = factory.createCustomer();
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);

        HoldResponse hold = bookingService.createHold(user.getId(),
                new HoldRequest(show.showId(), show.showSeatIds()));
        BookingResponse booking = bookingService.confirm(user.getId(),
                new ConfirmRequest(hold.holdId(), "TEN", "CARD"));

        assertThat(booking.subtotal()).isEqualByComparingTo("200");
        assertThat(booking.discountAmount()).isEqualByComparingTo("20.00");
        assertThat(booking.total()).isEqualByComparingTo("180.00");
    }

    @Test
    void failedPaymentReleasesSeats() {
        User user = factory.createCustomer();
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);
        List<Long> seats = show.showSeatIds();

        HoldResponse hold = bookingService.createHold(user.getId(),
                new HoldRequest(show.showId(), seats));
        BookingResponse booking = bookingService.confirm(user.getId(),
                new ConfirmRequest(hold.holdId(), null, MockPaymentGateway.FAIL_METHOD));

        assertThat(booking.status()).isEqualTo(Booking.Status.FAILED);
        assertThat(seatStatuses(seats)).containsOnly(ShowSeat.Status.AVAILABLE);
    }

    @Test
    void cancellationRefundsPerPolicyAndReleasesSeats() {
        User user = factory.createCustomer();
        // 10 days ahead -> within the >=48h band -> 100% refund.
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);
        List<Long> seats = show.showSeatIds();

        HoldResponse hold = bookingService.createHold(user.getId(),
                new HoldRequest(show.showId(), seats));
        BookingResponse booking = bookingService.confirm(user.getId(),
                new ConfirmRequest(hold.holdId(), null, "CARD"));

        BookingResponse cancelled = bookingService.cancel(user.getId(), booking.id());

        assertThat(cancelled.status()).isEqualTo(Booking.Status.CANCELLED);
        assertThat(cancelled.refundAmount()).isEqualByComparingTo("200.00");
        assertThat(seatStatuses(seats)).containsOnly(ShowSeat.Status.AVAILABLE);
    }

    @Test
    void cannotHoldAlreadyHeldSeats() {
        User a = factory.createCustomer();
        User b = factory.createCustomer();
        ShowFixture show = factory.createShow(1, 2, new BigDecimal("100"), 10);

        bookingService.createHold(a.getId(), new HoldRequest(show.showId(), show.showSeatIds()));

        assertThatThrownBy(() -> bookingService.createHold(b.getId(),
                new HoldRequest(show.showId(), show.showSeatIds())))
                .isInstanceOf(com.dmg.moviebooking.common.exception.ApiExceptions.SeatUnavailableException.class);
    }

    private List<ShowSeat.Status> seatStatuses(List<Long> seatIds) {
        return showSeatRepository.findAllById(seatIds).stream().map(ShowSeat::getStatus).toList();
    }
}
