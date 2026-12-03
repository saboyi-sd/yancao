package com.office.yancao.dto;

import lombok.Data;

/**
 * 请假查询DTO
 */
@Data
public class AttendanceLeaveQueryDTO {
    
    /** 页码 */
    private Integer pageNum = 1;
    
    /** 每页大小 */
    private Integer pageSize = 10;
    
    /** 请假状态 */
    private String status;
    
    /** 请假类型 */
    private String leaveType;
    
    /** 请假人名字 */
    private String username;
    
    /** 查询人角色：GROUP-班长 / DEPT-车间主任 */
    private String role;
    
    /** 查询人所在班组（班长查询时使用） */
    private String groupName;
    
    /** 审批状态：PENDING/APPROVED/REJECTED */
    private String approveStatus;
    
    /** 审批角色：GROUP/DEPT */
    private String approveRole;
}