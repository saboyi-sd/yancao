package com.office.yancao.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 回退烟丝逐箱明细
 */
@Data
public class ReturnTobaccoBox {

    private Long id;

    private Long recordId;

    private String batchId;

    private String boxNo;

    private BigDecimal weight;

    private Integer isDeleted;

    private LocalDateTime createTime;
}
