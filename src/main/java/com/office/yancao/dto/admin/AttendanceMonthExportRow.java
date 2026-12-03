package com.office.yancao.dto.admin;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class AttendanceMonthExportRow {
    private String userName;
    private String teamName;
    private Map<LocalDate, String> dailyMarks = new LinkedHashMap<>();
    private BigDecimal dayShiftDays = BigDecimal.ZERO;
    private BigDecimal middleShiftDays = BigDecimal.ZERO;
    private BigDecimal totalWorkDays = BigDecimal.ZERO;
    private BigDecimal extendHours = BigDecimal.ZERO;
}
