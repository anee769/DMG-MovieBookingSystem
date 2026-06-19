package com.dmg.moviebooking.notification;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A persisted record of a notification "sent" to a user. There is no real
 * email/SMS provider in scope; delivery is simulated and recorded here so the
 * async, non-blocking flow is observable and testable.
 */
@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class Notification extends BaseEntity {

    public enum Type {
        BOOKING_CONFIRMATION,
        BOOKING_CANCELLATION,
        SHOW_REMINDER
    }

    @Column(nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Type type;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false)
    private Instant sentAt;

    public Notification(Long userId, Type type, String message) {
        this.userId = userId;
        this.type = type;
        this.message = message;
        this.sentAt = Instant.now();
    }
}
