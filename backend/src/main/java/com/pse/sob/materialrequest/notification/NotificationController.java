package com.pse.sob.materialrequest.notification;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/material-requests")
class NotificationController {
    private final NotificationService notifications;
    private final EmailSettings settings;

    NotificationController(NotificationService notifications, EmailSettings settings) {
        this.notifications = notifications; this.settings = settings;
    }

    @org.springframework.web.bind.annotation.GetMapping("/email-settings")
    java.util.Map<String, Object> settings() { return settings.publicInfo(); }

    @PostMapping("/{id}/notifications/{notificationId}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resend(@PathVariable long id, @PathVariable long notificationId) { notifications.resend(id, notificationId); }
}
