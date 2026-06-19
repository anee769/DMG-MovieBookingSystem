package com.dmg.moviebooking.notification;

import com.dmg.moviebooking.notification.NotificationEvents.BookingCancelled;
import com.dmg.moviebooking.notification.NotificationEvents.BookingConfirmed;
import com.dmg.moviebooking.notification.NotificationEvents.ShowReminder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Delivers notifications off the request thread.
 *
 * <p>Listeners run {@code @Async} on the {@code notificationExecutor} and fire
 * {@code AFTER_COMMIT}, so:
 * <ul>
 *   <li>a customer's booking response is never delayed by notification work; and</li>
 *   <li>notifications are only sent for transactions that actually committed
 *       (no "your booking is confirmed" for a rolled-back booking).</li>
 * </ul>
 * Each handler persists in a new transaction since the trigger commit is done.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onBookingConfirmed(BookingConfirmed e) {
        String msg = "Booking #%d confirmed for '%s' at %s. Seats: %s. Total paid: %s."
                .formatted(e.bookingId(), e.movieTitle(), e.showTime(), e.seats(), e.total());
        deliver(e.userId(), Notification.Type.BOOKING_CONFIRMATION, msg);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onBookingCancelled(BookingCancelled e) {
        String msg = "Booking #%d for '%s' was cancelled. Refund: %s."
                .formatted(e.bookingId(), e.movieTitle(), e.refundAmount());
        deliver(e.userId(), Notification.Type.BOOKING_CANCELLATION, msg);
    }

    /** Reminders are published directly by the scheduler (not tx-bound), so a plain async listener. */
    @Async("notificationExecutor")
    @org.springframework.context.event.EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onShowReminder(ShowReminder e) {
        String msg = "Reminder: '%s' starts at %s (booking #%d). Enjoy the show!"
                .formatted(e.movieTitle(), e.showTime(), e.bookingId());
        deliver(e.userId(), Notification.Type.SHOW_REMINDER, msg);
    }

    private void deliver(Long userId, Notification.Type type, String message) {
        // Simulated delivery: in production this would call an email/SMS provider.
        log.info("[NOTIFY:{}] user={} :: {}", type, userId, message);
        notificationRepository.save(new Notification(userId, type, message));
    }
}
