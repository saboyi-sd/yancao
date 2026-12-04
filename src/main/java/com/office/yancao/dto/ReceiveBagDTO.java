package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

// 前端「称剩下」传入的一袋：只给剩余读数 + 箱号 + 剥制日期
@Data
public class ReceiveBagDTO {
    private Integer boxNo;        // 第几箱，缺省 1
    private BigDecimal remainKg;  // 取出这袋后秤上剩余(gross_after)
    private LocalDate peelDate;   // 剥制日期，缺省当天
}
