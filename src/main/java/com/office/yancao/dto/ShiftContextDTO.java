package com.office.yancao.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ShiftContextDTO {
    private LocalDate shiftDate;
    private String shiftType;
    private String shiftName;
    private LocalTime startTime;
    private LocalTime endTime;
    private String teamCode;
    private Long teamOrgId;
}
