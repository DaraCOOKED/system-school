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

    NotificationController(NotificationService notifications) { this.notifications = notifications; }

    @PostMapping("/{id}/resend-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resend(@PathVariable long id) { notifications.resend(id); }
}
