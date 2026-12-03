package com.office.yancao.dto.admin;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AttendanceMonthSummaryVO {
    private Long userId;
    private String userName;
    private Long teamId;
    private String teamName;
    private String yearMonth;
    private BigDecimal dayShiftDays = BigDecimal.ZERO;
    private BigDecimal middleShiftDays = BigDecimal.ZERO;
    private BigDecimal totalWorkDays = BigDecimal.ZERO;
    private BigDecimal extendHours = BigDecimal.ZERO;
    private BigDecimal tempLeaveHours = BigDecimal.ZERO;
    private BigDecimal vacationHours = BigDecimal.ZERO;
}
