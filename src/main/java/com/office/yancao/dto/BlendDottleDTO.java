package com.office.yancao.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 残烟丝掺兑扣减请求 DTO
 * 前端调用 /api/dottle/update-inventory 时提交的参数
 */
@Data
public class BlendDottleDTO {

    /** 数据库主键 id（前端 picker 选中后传回，精确锁定批次） */
    private Long batchDbId;

    /** 业务批次号（仅用于日志/记录，不再用于查询） */
    private String batchId;

    /** 本次掺兑袋数 */
    private Integer usedBags;

    /** 本次掺兑重量（kg） */
    private BigDecimal usedWeight;

    /** 班次（白班/中班/夜班） */
    private String shiftType;

    /** 操作员 */
    private String operator;

    /** 备注（全局共用） */
    private String notes;

    /** 岗位验证任务 ID（work_order_task.id），用于联动更新岗位验证状态 */
    private Long taskId;

    /** 工单 ID（work_order.id），用于回查任务 */
    private Long workOrderId;

    /** 本次掺兑实际勾选的烟丝袋 id（dottle_bag.id），用于回查剥制日期 */
    private List<Long> bagIds;
}
