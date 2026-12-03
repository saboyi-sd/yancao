package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class WorkOrderTask {
    private Long id;
    private Long workOrderId;
    private String segmentCode;
    private String segmentName;
    private Long sectionTypeId;
    private String pagePath;
    private Integer requiredCount;
    private Integer dataCount;
    private String assignedTeamCode;
    private LocalDate assignedShiftDate;
    private String assignedShiftType;
    private String status;
    private String currentStep;
    private Long operatorId;
    private LocalDateTime operatorTime;
    private Long sectionLeaderId;
    private LocalDateTime sectionLeaderTime;
    private Long followerId;
    private LocalDateTime followerTime;
    private Long workshopVerifierId;
    private LocalDateTime workshopTime;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
