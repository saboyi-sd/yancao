package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.ReturnTobaccoBlendDTO;
import com.office.yancao.dto.ReturnTobaccoReceiveDTO;
import com.office.yancao.dto.ReturnTobaccoShipDTO;
import com.office.yancao.dto.ReturnTobaccoStockBatchDTO;
import com.office.yancao.entity.ReturnTobacco;
import com.office.yancao.entity.ReturnTobaccoBox;
import com.office.yancao.service.ReturnTobaccoService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 回退烟丝管理（App 接收/掺兑 + 管理端查询）
 */
@RestController
@RequestMapping("/api/return-tobacco")
@RequiredArgsConstructor
public class ReturnTobaccoController {

    private final ReturnTobaccoService returnTobaccoService;

    /** App：接收登记 */
    @PostMapping("/receive")
    public Result<Long> receive(@RequestBody ReturnTobaccoReceiveDTO dto) {
        try {
            return Result.success(returnTobaccoService.receive(dto));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** App：掺兑 */
    @PostMapping("/blend")
    public Result<Long> blend(@RequestBody ReturnTobaccoBlendDTO dto) {
        try {
            return Result.success(returnTobaccoService.blend(dto));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** App：退走登记（牌号 + 批次 + 箱数） */
    @PostMapping("/ship")
    public Result<Long> ship(@RequestBody ReturnTobaccoShipDTO dto) {
        try {
            return Result.success(returnTobaccoService.ship(dto));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** App：回退记录（kind 可传 receive / blend） */
    @GetMapping("/records")
    public Result<List<ReturnTobacco>> records(@RequestParam(value = "kind", required = false) String kind,
                                               @RequestParam(value = "brandId", required = false) String brandId) {
        return Result.success(returnTobaccoService.list(kind, brandId));
    }

    /** App：接收库存批次（含剩余箱数/重量） */
    @GetMapping("/stock/batches")
    public Result<List<ReturnTobaccoStockBatchDTO>> stockBatches(
            @RequestParam("brandId") String brandId,
            @RequestParam(value = "boxType", required = false) String boxType) {
        try {
            return Result.success(returnTobaccoService.stockBatches(brandId, boxType));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** App：接收库存剩余箱子 */
    @GetMapping("/stock/boxes")
    public Result<List<ReturnTobaccoBox>> stockBoxes(
            @RequestParam("brandId") String brandId,
            @RequestParam(value = "boxType", required = false) String boxType,
            @RequestParam(value = "batchIds", required = false) String batchIds) {
        try {
            return Result.success(returnTobaccoService.stockBoxes(brandId, boxType, batchIds));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 管理端分页查询 */
    @GetMapping("/page")
    public Result<PageInfo<ReturnTobacco>> page(
            @RequestParam(value = "kind", required = false) String kind,
            @RequestParam(value = "brandId", required = false) String brandId,
            @RequestParam(value = "boxType", required = false) String boxType,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.success(returnTobaccoService.page(kind, brandId, boxType, keyword, pageNum, pageSize));
    }

    /** 记录详情（含箱子明细） */
    @GetMapping("/{id}")
    public Result<ReturnTobacco> detail(@PathVariable Long id) {
        try {
            return Result.success(returnTobaccoService.detail(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 删除记录 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            returnTobaccoService.delete(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }
}
