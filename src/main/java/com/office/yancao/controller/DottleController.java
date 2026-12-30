package com.office.yancao.controller;


import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.BlendDottleDTO;
import com.office.yancao.dto.FaultReportDTO;
import com.office.yancao.dto.ReceiveDottleDTO;
import com.office.yancao.entity.DottleBag;
import com.office.yancao.entity.DottleBatch;
import com.office.yancao.entity.DottleOperation;
import com.office.yancao.service.DottleBatchService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;


@RestController
@RequestMapping("/api/dottle")
@RequiredArgsConstructor
public class DottleController {

    private final DottleBatchService dottleBatchService;

    /**
     * 接收残烟丝
     */
    @PostMapping("/save")
    public Result<Long> saveBatch(@RequestBody ReceiveDottleDTO receiveDottleDTO) {
        try {
            return Result.success(dottleBatchService.receiveTobacco(receiveDottleDTO));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * 残烟丝掺兑扣减（残烟丝岗位调用）
     */
    @PostMapping("/update-inventory")
    public Result<Void> blendInventory(@RequestBody BlendDottleDTO dto) {
        try {
            dottleBatchService.blendTobacco(dto);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * 修改残烟丝接收信息
     */
    @PutMapping("/{id}")
    public Result<Long> updateBatch(@PathVariable Long id,
                                    @RequestBody ReceiveDottleDTO receiveDottleDTO) {
        try {
            return Result.success(dottleBatchService.updateBatch(id, receiveDottleDTO));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * 删除批次及其操作记录
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteBatch(@PathVariable Long id) {
        try {
            dottleBatchService.deleteBatch(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * 查询残烟丝
     */
    @GetMapping("/query")
    public Result<List<DottleBatch>> queryBatch(@RequestParam("brandId") String brandId) {
        List<DottleBatch> dottleBatch = dottleBatchService.selectDottleList(brandId);
        return Result.success(dottleBatch); // ✅ 返回成功 + 数据
    }

    /**
     * 查询当天残烟丝
     */
    @GetMapping("/queryDayDottle")
    public Result<List<DottleOperation>> queryDayDottle() {
        List<DottleOperation> dottleBatch = dottleBatchService.queryDayDottle();
        return Result.success(dottleBatch); // ✅ 返回成功 + 数据
    }

    /**
     * 后端查询残烟丝
     */
    @GetMapping("/getBatchList")
    public Result<PageInfo<DottleBatch>> queryAdminBatch(@RequestParam("brandId") String brandId,
                                                     @RequestParam("status") String status,
                                                     @RequestParam("sortField") String sortField,
                                                     @RequestParam("sortOrder") String sortOrder,
                                                     @RequestParam("page") int page,
                                                     @RequestParam("pageSize") int pageSize) {
        PageInfo<DottleBatch> dottleBatch = dottleBatchService.queryAdminBatch(brandId,status,sortField,sortOrder,page,pageSize);
        return Result.success(dottleBatch); // ✅ 返回成功 + 数据
    }

    /**
     * 查询残烟丝
     */
    @GetMapping("/operation")
    public Result<List<DottleOperation>> queryOperationBatch() {
        List<DottleOperation> dottleBatch = dottleBatchService.queryOperationBatch();
        return Result.success(dottleBatch); // ✅ 返回成功 + 数据
    }

    /**
     * 查询过期残烟丝
     */
    @GetMapping("/queryExpire")
    public Result<List<DottleBatch>> queryExpireBatch() {
        List<DottleBatch> dottleBatch = dottleBatchService.queryExpireBatch();
        return Result.success(dottleBatch); // ✅ 返回成功 + 数据
    }

    /**
     * 查询某批次的取袋记录（残烟丝标识单）
     */
    @GetMapping("/{id}/bags")
    public Result<List<DottleBag>> listBags(@PathVariable Long id) {
        return Result.success(dottleBatchService.listBags(id));
    }

    /**
     * 前端约定路径：查询某批次袋明细（按批次主键ID）
     */
    @GetMapping("/bags/{batchId}")
    public Result<List<DottleBag>> listBagsByBatchId(@PathVariable Long batchId) {
        return Result.success(dottleBatchService.listBags(batchId));
    }

    /**
     * 导出残烟丝标识单 Word（按批次主键ID返回 blob）
     */
    @GetMapping("/export/{batchId}")
    public ResponseEntity<byte[]> exportBagsWord(@PathVariable Long batchId) {
        DottleBatch batch = dottleBatchService.getBatchDetail(batchId);
        byte[] data = dottleBatchService.exportBagsWord(batchId);
        String brandName = batch.getBrandName() == null ? "" : batch.getBrandName();
        String fileName = "残烟丝标识单_" + batch.getBatchId() + "_" + brandName + ".docx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(data);
    }

}
