package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// 接收掺兑烟丝
@Data
public class ReceiveDottleDTO {
    private String batchId;
    private String brandId;
    private LocalDate receiveDate;
    private Integer totalBags;
    private BigDecimal totalWeight;
    private String shiftType;
    private String operator;
    private String status;
    private String remark;

    // 逐袋称重（递减法）+ 最后剩余说明
    private List<ReceiveBagDTO> bags;   // 逐袋称重记录，可为空
    private BigDecimal lastRemainKg;    // 最后剩余重量（一般 = 末条 remain）
    private String lastRemainType;       // packaging / lastbag / other，可空
    private String lastRemainNote;       // 补充说明，可空
}
