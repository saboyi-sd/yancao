package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ShiftHandover {
    private Long id;
    private Long workOrderId;
    private String fromTeamCode;
    private String toTeamCode;
    private LocalDate fromShiftDate;
    private String fromShiftType;
    private LocalDate toShiftDate;
    private String toShiftType;
    private String status;
    private String snapshotJson;
    private Long initiatedBy;
    private LocalDateTime initiatedTime;
    private Long confirmedBy;
    private LocalDateTime confirmedTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
