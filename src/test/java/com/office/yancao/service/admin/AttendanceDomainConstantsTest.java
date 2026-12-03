package com.office.yancao.service.admin;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AttendanceDomainConstantsTest {

    @Test
    public void nightShiftBelongsToMiddleShiftCategory() {
        assertEquals(
                AttendanceDomainConstants.SHIFT_MID,
                AttendanceDomainConstants.shiftCategory(AttendanceDomainConstants.SHIFT_NIGHT)
        );
    }

    @Test
    public void halfDayWorkIsHalfAttendanceDay() {
        assertEquals(
                new BigDecimal("0.50"),
                AttendanceDomainConstants.resolveAttendanceDays(
                        AttendanceDomainConstants.STATUS_WORK,
                        AttendanceDomainConstants.ATTENDANCE_HALF_DAY
                )
        );
    }

    @Test
    public void leaveNeverAddsAttendanceDays() {
        assertEquals(
                BigDecimal.ZERO.setScale(2),
                AttendanceDomainConstants.resolveAttendanceDays(
                        AttendanceDomainConstants.STATUS_LEAVE,
                        AttendanceDomainConstants.ATTENDANCE_FULL_DAY
                )
        );
    }

    @Test
    public void durationIsCalculatedFromActualMinutes() {
        assertEquals(
                new BigDecimal("2.50"),
                AttendanceDomainConstants.calculateDurationHours(
                        LocalDateTime.of(2026, 12, 2, 16, 0),
                        LocalDateTime.of(2026, 12, 2, 18, 30)
                )
        );
    }
}
