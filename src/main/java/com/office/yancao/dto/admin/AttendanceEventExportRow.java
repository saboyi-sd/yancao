package com.office.yancao.dto.admin;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceEventExportRow {
    private String userName;
    private String teamName;
    private LocalDate attendanceDate;
    private String shiftType;
    private String eventType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal durationHours;
    private String remark;
}
