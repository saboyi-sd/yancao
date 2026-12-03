package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalTime;

@Data
public class ShiftDefinition {
    private String shiftType;
    private String shiftName;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer crossDay;
    private Integer sort;
}
