package com.mindfire.leavemanagement.leaveservice.service;

import java.time.LocalDate;

public interface WorkingDayCalculator {

    /**
     * Counts days between the two dates (both included), skipping Saturday and Sunday.
     */
    int countWorkingDays(LocalDate startDate, LocalDate endDate);
}
