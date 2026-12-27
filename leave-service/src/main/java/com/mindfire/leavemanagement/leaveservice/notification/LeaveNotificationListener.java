package com.mindfire.leavemanagement.leaveservice.notification;

import com.mindfire.leavemanagement.leaveservice.config.AsyncConfig;
import com.mindfire.leavemanagement.leaveservice.config.NotificationProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class LeaveNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(LeaveNotificationListener.class);

    private final EmailNotificationService emailNotificationService;
    private final NotificationProperties notificationProperties;

    public LeaveNotificationListener(
            EmailNotificationService emailNotificationService, NotificationProperties notificationProperties) {
        this.emailNotificationService = emailNotificationService;
        this.notificationProperties = notificationProperties;
    }

    /**
     * Runs on a separate thread and only after commit, so a rolled back approval never sends a mail.
     */
    @Async(AsyncConfig.NOTIFICATION_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLeaveDecision(LeaveDecisionEvent event) {
        if (!notificationProperties.enabled()) {
            log.debug("Notifications disabled, skipping email for leave id={}", event.leaveId());
            return;
        }
        try {
            emailNotificationService.sendLeaveDecision(event);
            log.info("Sent {} notification for leave id={}", event.status(), event.leaveId());
        } catch (MailException ex) {
            log.error("Failed to send {} notification for leave id={}", event.status(), event.leaveId(), ex);
        }
    }
}
