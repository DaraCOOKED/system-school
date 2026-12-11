package com.pse.sob.materialrequest.notification;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class NotificationListener {
    private final NotificationService notifications;

    NotificationListener(NotificationService notifications) { this.notifications = notifications; }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void afterCommit(DecisionEvent event) {
        notifications.process(event.requestId(), event.notificationType());
    }
}
