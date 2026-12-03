package com.office.yancao.dto;

import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import lombok.Data;

import java.util.List;

/**
 * 请假申请详情DTO
 */
@Data
public class AttendanceLeaveDetailDTO {
    
    /** 请假申请信息 */
    private AttendanceLeaveApply apply;
    
    /** 审批记录列表 */
    private List<AttendanceLeaveApprove> approvals;
}