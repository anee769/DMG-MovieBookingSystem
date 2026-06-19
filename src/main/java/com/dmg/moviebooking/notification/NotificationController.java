package com.dmg.moviebooking.notification;

import com.dmg.moviebooking.security.AppUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public record NotificationView(Long id, Notification.Type type, String message, Instant sentAt) {
    }

    @GetMapping
    @Operation(summary = "List the current user's notifications (confirmations, reminders, etc.)")
    @Transactional(readOnly = true)
    public List<NotificationView> myNotifications(@AuthenticationPrincipal AppUserPrincipal user) {
        return notificationRepository.findByUserIdOrderBySentAtDesc(user.getUserId()).stream()
                .map(n -> new NotificationView(n.getId(), n.getType(), n.getMessage(), n.getSentAt()))
                .toList();
    }
}
