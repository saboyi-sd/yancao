package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class WorkOrder {
    private Long id;
    private String batchNo;
    private String brand;
    private String lineCode;
    private LocalDate productionDate;
    private String shiftType;
    private String teamCode;
    private Long classId;
    private Long createdBy;
    private String status;
    private String yield;
    private String number;
    private String remark;
    private String images;
    private Integer isDeleted;
    private Long deletedBy;
    private LocalDateTime deletedTime;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
