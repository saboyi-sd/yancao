package com.office.yancao.dto.admin;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AttendanceEventMonthlyTotalDTO {
    private Long userId;
    private BigDecimal extendHours = BigDecimal.ZERO;
    private BigDecimal tempLeaveHours = BigDecimal.ZERO;
    private BigDecimal vacationHours = BigDecimal.ZERO;
}
