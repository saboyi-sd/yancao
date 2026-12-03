package com.office.yancao.controller;

import com.office.yancao.dto.VerificationApproveDTO;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.service.VerificationWorkflowService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
@Validated
public class VerificationWorkflowController {

    private final VerificationWorkflowService workflowService;

    @PostMapping("/approve")
    public Result<WorkOrderTask> approve(@Valid @RequestBody VerificationApproveDTO dto) {
        return Result.success(workflowService.approve(dto));
    }

    @PostMapping("/exception")
    public Result<WorkOrderTask> exception(@Valid @RequestBody VerificationApproveDTO dto) {
        return Result.success(workflowService.markException(dto));
    }

    @GetMapping("/tasks")
    public Result<List<WorkOrderTask>> tasks(@RequestParam String batchId) {
        return Result.success(workflowService.getTasksByBatch(batchId));
    }
}
