package com.mindfire.leavemanagement.leaveservice.notification;

import com.mindfire.leavemanagement.leaveservice.config.NotificationProperties;
import java.util.Locale;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationServiceImpl implements EmailNotificationService {

    private final JavaMailSender mailSender;
    private final NotificationProperties notificationProperties;

    public EmailNotificationServiceImpl(JavaMailSender mailSender, NotificationProperties notificationProperties) {
        this.mailSender = mailSender;
        this.notificationProperties = notificationProperties;
    }

    @Override
    public void sendLeaveDecision(LeaveDecisionEvent event) {
        String decision = event.status().name().toLowerCase(Locale.ROOT);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(notificationProperties.from());
        message.setTo(event.employeeEmail());
        message.setSubject("Your %s leave request has been %s".formatted(event.leaveType(), decision));
        message.setText(buildBody(event, decision));
        mailSender.send(message);
    }

    private String buildBody(LeaveDecisionEvent event, String decision) {
        String comment =
                event.reviewerComment() == null || event.reviewerComment().isBlank() ? "-" : event.reviewerComment();
        return """
                Hi %s,

                Your %s leave request from %s to %s (%d working day(s)) has been %s by %s.

                Comment: %s

                Regards,
                Leave Management System
                """
                .formatted(
                        event.employeeName(),
                        event.leaveType(),
                        event.startDate(),
                        event.endDate(),
                        event.totalDays(),
                        decision,
                        event.reviewerName(),
                        comment);
    }
}
