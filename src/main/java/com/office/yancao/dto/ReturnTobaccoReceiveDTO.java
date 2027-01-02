package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * App：回退烟丝接收登记
 */
@Data
public class ReturnTobaccoReceiveDTO {

    private String brandId;

    private String brandName;

    private String batchId;

    /** 木箱 / 纸箱 */
    private String boxType;

    private LocalDate returnDate;

    private Integer totalCount;

    private BigDecimal totalWeight;

    private String shiftType;

    private String operator;

    private String remark;

    /** 每箱明细（手工录入箱号与重量） */
    private List<BoxItem> boxes;

    @Data
    public static class BoxItem {
        private String boxNo;
        private BigDecimal weight;
    }
}
