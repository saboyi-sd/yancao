package com.office.yancao.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 牌号工艺版本表
 */
@Data
public class BrandProcessVersion {

    /** 主键ID */
    private Long id;

    /** 牌号 */
    private String brand;

    /** 料编码 */
    private String materialCode;

    /** 香编码 */
    private String flavorCode;

    /** 加料比例 */
    private BigDecimal materialRatio;

    /** 加香比例(%) */
    private BigDecimal flavorRatio;

    /** 工艺单 */
    private String processDoc;

    /** 生效批次号（展示用） */
    private String effectiveBatchNo;

    /** 生效批次序号（比较用） */
    private Integer effectiveBatchIndex;

    /** 1启用 0停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 创建用户 */
    private Long createUser;
}
