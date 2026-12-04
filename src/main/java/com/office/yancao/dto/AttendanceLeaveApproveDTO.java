package com.office.yancao.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class AttendanceLeaveApproveDTO {

    @NotBlank(message = "审批结果不能为空")
    @Pattern(regexp = "APPROVED|REJECTED", message = "审批结果只能为APPROVED或REJECTED")
    private String approveStatus;

    @Size(max = 255, message = "审批意见不能超过255个字符")
    private String approveOpinion;
}
