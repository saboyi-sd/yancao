package com.office.yancao.controller;

import com.office.yancao.dto.ShiftHandoverDecisionDTO;
import com.office.yancao.dto.ShiftHandoverInitiateDTO;
import com.office.yancao.dto.WorkDTO;
import com.office.yancao.dto.WorkOrderDetailDTO;
import com.office.yancao.entity.ShiftHandover;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.service.ShiftHandoverService;
import com.office.yancao.service.WorkOrderService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;
    private final ShiftHandoverService shiftHandoverService;

    @PostMapping
    public Result<WorkOrderDetailDTO> create(@RequestBody WorkDTO workDTO) {
        return Result.success(workOrderService.create(workDTO));
    }

    @GetMapping("/today")
    public Result<List<WorkOrderDetailDTO>> today() {
        return Result.success(workOrderService.listCurrentWorkOrders());
    }

    @GetMapping("/{id}")
    public Result<WorkOrderDetailDTO> detail(@PathVariable Long id) {
        return Result.success(workOrderService.getDetail(id));
    }

    @GetMapping("/by-batch")
    public Result<WorkOrderDetailDTO> detailByBatch(@RequestParam String batchNo) {
        return Result.success(workOrderService.getDetailByBatch(batchNo));
    }

    @PostMapping("/{id}/handover")
    public Result<ShiftHandover> initiateHandover(@PathVariable Long id,
                                                   @RequestBody(required = false) ShiftHandoverInitiateDTO dto) {
        String remark = dto == null ? null : dto.getRemark();
        return Result.success(shiftHandoverService.initiate(id, remark));
    }

    @PostMapping("/{id}/handover/{handoverId}/confirm")
    public Result<WorkOrder> confirmHandover(@PathVariable Long id,
                                             @PathVariable Long handoverId,
                                             @RequestBody(required = false) ShiftHandoverDecisionDTO dto) {
        String remark = dto == null ? null : dto.getRemark();
        return Result.success(shiftHandoverService.confirm(id, handoverId, remark));
    }

    @PostMapping("/{id}/handover/{handoverId}/reject")
    public Result<ShiftHandover> rejectHandover(@PathVariable Long id,
                                                @PathVariable Long handoverId,
                                                @RequestBody(required = false) ShiftHandoverDecisionDTO dto) {
        String remark = dto == null ? null : dto.getRemark();
        return Result.success(shiftHandoverService.reject(id, handoverId, remark));
    }

    @GetMapping("/{id}/handovers")
    public Result<List<ShiftHandover>> handovers(@PathVariable Long id) {
        workOrderService.getDetail(id);
        return Result.success(shiftHandoverService.history(id));
    }
}
