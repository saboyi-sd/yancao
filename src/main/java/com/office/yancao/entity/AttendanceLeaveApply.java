package com.office.yancao.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 请假申请实体类
 */
@Data
public class AttendanceLeaveApply {
    
    /** 主键ID */
    private Long id;
    
    /** 申请人ID */
    private Long userId;
    
    /** 申请人姓名 */
    private String userName;
    
    /** 所在班组 */
    private String groupName;

    /** 请假班次：DAY/MID/NIGHT */
    private String leaveShiftType;
    
    /** 请假类型：事假/病假/年假/调休 */
    private String leaveType;
    
    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;
    
    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;
    
    /** 附件图片 */
    private String images;
    
    /** 备注说明 */
    private String remark;
    
    /** 申请状态：DRAFT/APPLYING/APPROVED/REJECTED/CANCELLED */
    private String status;
    
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 班长审批状态，仅用于接口展示 */
    private String groupApproveStatus;

    /** 主任审批状态，仅用于接口展示 */
    private String deptApproveStatus;
}
