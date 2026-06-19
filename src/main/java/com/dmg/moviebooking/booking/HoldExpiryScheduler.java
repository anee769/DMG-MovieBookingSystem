package com.dmg.moviebooking.booking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically releases seat holds that have passed their expiry, returning
 * their seats to AVAILABLE. This is what makes holds "time-bound" — a customer
 * who abandons checkout never blocks a seat indefinitely.
 */
@Component
public class HoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryScheduler.class);

    private final BookingService bookingService;

    public HoldExpiryScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${app.booking.hold-sweep-interval-ms}")
    public void sweep() {
        int released = bookingService.releaseExpiredHolds();
        if (released > 0) {
            log.info("Released {} expired seat hold(s)", released);
        }
    }
}
