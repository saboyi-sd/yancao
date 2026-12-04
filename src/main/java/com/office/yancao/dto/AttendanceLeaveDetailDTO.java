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

    /** 当前用户是否可以执行班长审批 */
    private Boolean canGroupApprove = Boolean.FALSE;

    /** 当前用户是否可以执行车间主任审批 */
    private Boolean canDeptApprove = Boolean.FALSE;

    /** 附件图片列表 */
    private List<String> imageUrls;
}
