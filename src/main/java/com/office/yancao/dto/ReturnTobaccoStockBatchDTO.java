package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 回退烟丝库存批次（剩余箱子按批次汇总）
 */
@Data
public class ReturnTobaccoStockBatchDTO {

    private String batchId;

    /** 剩余可掺兑箱数 */
    private Integer count;

    /** 剩余可掺兑重量(kg) */
    private BigDecimal weight;

    /** 接收总箱数 */
    private Integer totalCount;
}
