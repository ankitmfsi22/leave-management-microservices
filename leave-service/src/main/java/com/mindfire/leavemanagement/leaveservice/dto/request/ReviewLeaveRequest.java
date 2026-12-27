package com.mindfire.leavemanagement.leaveservice.dto.request;

import jakarta.validation.constraints.Size;

public record ReviewLeaveRequest(@Size(max = 500) String comment) {

    public String trimmedComment() {
        return comment == null || comment.isBlank() ? null : comment.trim();
    }
}
