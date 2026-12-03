package com.office.yancao.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// 残烟丝取袋记录 / 标识单明细（递减法逐袋称重）
@Data
public class DottleBag {
    private Long id;
    private Long batchId;              // dottle_batch.id
    private Integer seq;               // 全局称重顺序（第几次称）
    private Integer boxNo;             // 编号第1个数字：第几箱
    private Integer bagInBox;          // 编号第2个数字：该箱第几袋
    private BigDecimal grossBeforeKg;   // 取这袋前剩余（首条=整批毛重）
    private BigDecimal grossAfterKg;   // 取出这袋后上秤剩余
    private BigDecimal bagWeightKg;    // 本袋净重 = before-after（后端算）
    private LocalDate peelDate;        // 剥制日期（逐袋可设，默认当天）
    private LocalDate expireDate;      // = peelDate + 30（后端算）
    private LocalDate receiveDate;     // 接收当天
    private String shiftType;          // 班次/班组
    private String operator;
    private Integer isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
