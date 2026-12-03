package com.office.yancao.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 请假审批记录实体类
 */
@Data
public class AttendanceLeaveApprove {
    
    /** 主键ID */
    private Long id;
    
    /** 关联的请假申请ID */
    private Long applyId;
    
    /** 审批角色：GROUP/DEPT */
    private String approveRole;
    
    /** 审批人ID */
    private Long approveUser;
    
    /** 审批意见 */
    private String approveOpinion;
    
    /** 审批状态：PENDING/APPROVED/REJECTED */
    private String approveStatus;
    
    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime approveTime;
}