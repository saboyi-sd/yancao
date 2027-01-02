package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * App：回退烟丝掺兑（勾选接收库存中的箱子掺入目标批次）
 */
@Data
public class ReturnTobaccoBlendDTO {

    private String targetBrandId;

    private String targetBrandName;

    private String targetBatchId;

    /** 掺入牌号 */
    private String brandId;

    private String brandName;

    /** 掺入批次号，可多选 */
    private List<String> batches;

    /** 木箱 / 纸箱 */
    private String boxType;

    private String shiftType;

    private String operator;

    private String remark;

    /** 勾选的箱子 */
    private List<BoxItem> boxes;

    @Data
    public static class BoxItem {
        private String batchId;
        private String boxNo;
        private BigDecimal weight;
    }
}
