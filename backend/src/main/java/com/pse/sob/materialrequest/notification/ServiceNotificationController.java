package com.pse.sob.materialrequest.notification;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/services")
class ServiceNotificationController {
    private final ServiceRequestNotificationService notifications;
    ServiceNotificationController(ServiceRequestNotificationService notifications) { this.notifications = notifications; }

    @PostMapping("/{code}/{id}/notifications/{notificationId}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retry(@PathVariable String code, @PathVariable long id, @PathVariable long notificationId) {
        notifications.retry(code, id, notificationId);
    }
}
