package com.mindfire.leavemanagement.leaveservice.service.impl;

import com.mindfire.leavemanagement.leaveservice.service.WorkingDayCalculator;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class WorkingDayCalculatorImpl implements WorkingDayCalculator {

    private static final Set<DayOfWeek> WEEKEND = EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);

    @Override
    public int countWorkingDays(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            return 0;
        }
        return (int) startDate
                .datesUntil(endDate.plusDays(1))
                .filter(date -> !WEEKEND.contains(date.getDayOfWeek()))
                .count();
    }
}
