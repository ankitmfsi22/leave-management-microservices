package com.mindfire.leavemanagement.leaveservice.notification;

public interface EmailNotificationService {

    void sendLeaveDecision(LeaveDecisionEvent event);
}
