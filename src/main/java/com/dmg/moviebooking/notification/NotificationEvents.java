package com.dmg.moviebooking.notification;

/**
 * Domain events that trigger notifications. Published by services and consumed
 * asynchronously after the originating transaction commits, so the booking flow
 * never blocks on (or is rolled back by) notification delivery.
 */
public final class NotificationEvents {

    private NotificationEvents() {
    }

    public record BookingConfirmed(Long userId, Long bookingId, String movieTitle,
                                   String showTime, String seats, String total) {
    }

    public record BookingCancelled(Long userId, Long bookingId, String movieTitle,
                                   String refundAmount) {
    }

    public record ShowReminder(Long userId, Long bookingId, String movieTitle,
                               String showTime) {
    }
}
