package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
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
}
