package com.dmg.moviebooking.booking;

import com.dmg.moviebooking.booking.BookingRepositories.BookingRepository;
import com.dmg.moviebooking.notification.NotificationEvents.ShowReminder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Publishes a one-off reminder for each confirmed booking whose show starts
 * within the configured lead window. Reminders are sent asynchronously by the
 * notification listener, so this sweep never blocks and is idempotent via the
 * {@code reminderSent} flag.
 */
@Component
public class ReminderScheduler {

    private final BookingRepository bookingRepository;
    private final ApplicationEventPublisher events;
    private final long leadMinutes;

    public ReminderScheduler(BookingRepository bookingRepository,
                             ApplicationEventPublisher events,
                             @Value("${app.reminder.lead-minutes}") long leadMinutes) {
        this.bookingRepository = bookingRepository;
        this.events = events;
        this.leadMinutes = leadMinutes;
    }

    @Scheduled(fixedDelayString = "${app.reminder.sweep-interval-ms}")
    @Transactional
    public void dispatchDueReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusMinutes(leadMinutes);
        List<Booking> due = bookingRepository
                .findByStatusAndReminderSentFalseAndShow_StartTimeBetween(
                        Booking.Status.CONFIRMED, now, windowEnd);

        for (Booking b : due) {
            b.setReminderSent(true);
            events.publishEvent(new ShowReminder(b.getUserId(), b.getId(),
                    b.getShow().getMovie().getTitle(), b.getShow().getStartTime().toString()));
        }
    }
}
