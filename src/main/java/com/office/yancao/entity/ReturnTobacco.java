package com.office.yancao.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 回退烟丝记录（接收 / 掺兑）
 */
@Data
public class ReturnTobacco {

    private Long id;

    /** receive 接收 / blend 掺兑 */
    private String kind;

    /** 接收批次号；掺兑时为掺入批次号(逗号分隔) */
    private String batchId;

    private String brandId;

    private String brandName;

    /** 木箱 / 纸箱 */
    private String boxType;

    private Integer totalCount;

    private BigDecimal totalWeight;

    private LocalDate returnDate;

    private LocalDate expireDate;

    private String shiftType;

    private String targetBrandId;

    private String targetBrandName;

    private String targetBatchId;

    private String remark;

    private String operator;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 逐箱明细（非表字段） */
    private List<ReturnTobaccoBox> boxes;

    /** 剩余箱数（接收记录：扣除已掺兑箱子后的数量） */
    private Integer remainingCount;

    /** 剩余重量(kg)（接收记录） */
    private BigDecimal remainingWeight;
}
