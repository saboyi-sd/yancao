package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

@Data
public class AttendanceDaySaveDTO {

    @NotNull(message = "员工不能为空")
    private Long userId;

    @NotNull(message = "考勤日期不能为空")
    private LocalDate attendanceDate;

    @NotBlank(message = "班次不能为空")
    private String shiftType;

    @NotBlank(message = "考勤状态不能为空")
    private String workStatus;

    @NotBlank(message = "出勤单位不能为空")
    private String attendanceUnit;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
