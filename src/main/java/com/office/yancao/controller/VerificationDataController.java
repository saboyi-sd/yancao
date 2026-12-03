package com.office.yancao.controller;

import com.office.yancao.entity.VerificationData;
import com.office.yancao.service.VerificationDataService;
import com.office.yancao.service.VerificationWorkflowService;
import com.office.yancao.service.WorkOrderService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class VerificationDataController {

    private final VerificationDataService verificationDataService;
    private final VerificationWorkflowService verificationWorkflowService;
    private final WorkOrderService workOrderService;

    @PostMapping("/save")
    public Result<String> create(@RequestBody VerificationData data) {
        verificationWorkflowService.submitOperatorData(data);
        return Result.success("保存成功");
    }


    // 根据批次号和段查询一条最新记录
    @GetMapping("/byBatchIdAndSegment")
    public Result<VerificationData> getByBatchIdAndSegment(
            @RequestParam String batchId,
            @RequestParam String segment) {
        workOrderService.getDetailByBatch(batchId);
        return Result.success(verificationDataService.getLatestByBatchIdAndSegment(batchId, segment));
    }


}
