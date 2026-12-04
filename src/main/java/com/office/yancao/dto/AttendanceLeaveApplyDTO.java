package com.office.yancao.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceLeaveApplyDTO {

    @NotBlank(message = "请假类型不能为空")
    @Size(max = 30, message = "请假类型长度不能超过30个字符")
    private String leaveType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    /** APP简化提交：班次 */
    private String leaveShiftType;

    /** APP简化提交：开始日期 */
    private LocalDate startDate;

    /** APP简化提交：结束日期 */
    private LocalDate endDate;

    @Size(max = 1000, message = "附件地址过长")
    private String images;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
