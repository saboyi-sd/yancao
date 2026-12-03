package com.office.yancao.service.admin;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 考勤领域固定值。数据库保存稳定英文代码，中文只用于展示。
 */
public final class AttendanceDomainConstants {

    public static final String SHIFT_DAY = "DAY";
    public static final String SHIFT_MID = "MID";
    public static final String SHIFT_NIGHT = "NIGHT";

    public static final String STATUS_WORK = "WORK";
    public static final String STATUS_DUTY = "DUTY";
    public static final String STATUS_LEAVE = "LEAVE";
    public static final String STATUS_ABSENT = "ABSENT";
    public static final String STATUS_REST = "REST";

    public static final String ATTENDANCE_FULL_DAY = "FULL_DAY";
    public static final String ATTENDANCE_HALF_DAY = "HALF_DAY";
    public static final String ATTENDANCE_NONE = "NONE";

    public static final String EVENT_EXTEND = "EXTEND";
    public static final String EVENT_TEMP_LEAVE = "TEMP_LEAVE";
    public static final String EVENT_VACATION = "VACATION";

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_DIRECTOR = "DIRECTOR";
    public static final String ROLE_DEPUTY_DIRECTOR = "DEPUTY_DIRECTOR";
    public static final String ROLE_ADMINISTRATOR = "ADMINISTRATOR";
    public static final String ROLE_TEAM_LEADER = "TEAM_LEADER";
    public static final String ROLE_DEPUTY_TEAM_LEADER = "DEPUTY_TEAM_LEADER";

    public static final Set<String> SHIFT_TYPES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(SHIFT_DAY, SHIFT_MID, SHIFT_NIGHT)));

    public static final Set<String> WORK_STATUSES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    STATUS_WORK, STATUS_DUTY, STATUS_LEAVE, STATUS_REST)));

    public static final Set<String> EVENT_TYPES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    EVENT_EXTEND, EVENT_TEMP_LEAVE, EVENT_VACATION)));

    public static final Set<String> TEAM_LEADER_ROLES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(ROLE_TEAM_LEADER, ROLE_DEPUTY_TEAM_LEADER)));

    public static final Set<String> MANAGEMENT_ROLES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    ROLE_DIRECTOR, ROLE_DEPUTY_DIRECTOR, ROLE_ADMINISTRATOR)));

    private AttendanceDomainConstants() {
    }

    public static BigDecimal resolveAttendanceDays(String workStatus, String attendanceUnit) {
        if (!STATUS_WORK.equals(workStatus) && !STATUS_DUTY.equals(workStatus)) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (ATTENDANCE_HALF_DAY.equals(attendanceUnit)) {
            return new BigDecimal("0.50");
        }
        if (!ATTENDANCE_FULL_DAY.equals(attendanceUnit)) {
            throw new IllegalArgumentException("请选择全天或半天");
        }
        return new BigDecimal("1.00");
    }

    public static BigDecimal calculateDurationHours(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("结束时间必须晚于开始时间");
        }
        long minutes = Duration.between(startTime, endTime).toMinutes();
        if (minutes <= 0 || minutes > 24 * 60) {
            throw new IllegalArgumentException("单条明细时长必须在24小时以内");
        }
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /**
     * 夜班计入中班，但数据库保留NIGHT原始值。
     */
    public static String shiftCategory(String shiftType) {
        if (SHIFT_MID.equals(shiftType) || SHIFT_NIGHT.equals(shiftType)) {
            return SHIFT_MID;
        }
        return SHIFT_DAY;
    }
}
