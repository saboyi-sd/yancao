package com.office.yancao.dto.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceEventSaveDTO {

    private Long id;

    @NotNull(message = "班组不能为空")
    private Long teamId;

    @NotNull(message = "员工不能为空")
    private Long userId;

    @NotNull(message = "考勤日期不能为空")
    private LocalDate attendanceDate;

    @NotBlank(message = "班次不能为空")
    private String shiftType;

    @NotBlank(message = "明细类型不能为空")
    private String eventType;

    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    @Size(max = 255, message = "原因不能超过255个字符")
    private String remark;
}
