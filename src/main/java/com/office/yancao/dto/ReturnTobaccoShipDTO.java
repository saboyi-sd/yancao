package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * App：烟丝退走（拉走某牌号某批次的箱子）
 */
@Data
public class ReturnTobaccoShipDTO {

    private String brandId;

    private String brandName;

    private String batchId;

    /** 木箱 / 纸箱 */
    private String boxType;

    /** 退走箱数 */
    private Integer count;

    /** 退走重量(kg)，可不填 */
    private BigDecimal weight;

    private String shiftType;

    private String operator;

    private String remark;
}
