package com.mindfire.leavemanagement.leaveservice.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WorkingDayCalculatorImplTest {

    private final WorkingDayCalculatorImpl calculator = new WorkingDayCalculatorImpl();

    @Test
    void skipsWeekends() {
        assertThat(calculator.countWorkingDays(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 8)))
                .isEqualTo(3);
    }

    @Test
    void returnsZeroForWeekendOnlyRange() {
        assertThat(calculator.countWorkingDays(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6)))
                .isZero();
    }

    @Test
    void returnsZeroWhenEndIsBeforeStart() {
        assertThat(calculator.countWorkingDays(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 7)))
                .isZero();
    }
}
