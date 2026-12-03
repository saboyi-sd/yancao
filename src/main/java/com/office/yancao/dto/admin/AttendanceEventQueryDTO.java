package com.office.yancao.dto.admin;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class AttendanceEventQueryDTO {
    private Long teamId;
    private Long userId;
    private String eventType;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
