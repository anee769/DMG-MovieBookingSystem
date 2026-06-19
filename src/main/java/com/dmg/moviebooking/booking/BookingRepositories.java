package com.dmg.moviebooking.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public final class BookingRepositories {

    private BookingRepositories() {
    }

    public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {
        /** Active holds that have passed their expiry — released by the sweeper. */
        List<SeatHold> findByStatusAndExpiresAtBefore(SeatHold.Status status, Instant cutoff);
    }

    public interface BookingRepository extends JpaRepository<Booking, Long> {
        List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

        /** Confirmed bookings due a reminder: show starts within the lead window. */
        List<Booking> findByStatusAndReminderSentFalseAndShow_StartTimeBetween(
                Booking.Status status, java.time.LocalDateTime from, java.time.LocalDateTime to);
    }
}
