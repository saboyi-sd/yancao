package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.constraints.Pattern;

@Data
public class AttendanceSummaryQueryDTO {
    private Long teamId;

    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "月份格式必须为yyyy-MM")
    private String yearMonth;

    private String keyword;
}
