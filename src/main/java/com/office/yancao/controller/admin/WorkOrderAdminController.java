package com.office.yancao.controller.admin;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.WorkOrderDetailDTO;
import com.office.yancao.dto.admin.AdminWorkOrderQueryDTO;
import com.office.yancao.dto.admin.AdminWorkOrderSaveDTO;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.service.admin.WorkOrderAdminService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/work-orders")
@RequiredArgsConstructor
@Validated
public class WorkOrderAdminController {

    private final WorkOrderAdminService workOrderAdminService;

    @GetMapping
    public Result<PageInfo<WorkOrder>> page(AdminWorkOrderQueryDTO query) {
        return Result.success(workOrderAdminService.page(query));
    }

    @GetMapping("/{id}")
    public Result<WorkOrderDetailDTO> detail(@PathVariable Long id) {
        return Result.success(workOrderAdminService.detail(id));
    }

    @PostMapping
    public Result<WorkOrderDetailDTO> create(@Valid @RequestBody AdminWorkOrderSaveDTO dto) {
        return Result.success(workOrderAdminService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<WorkOrderDetailDTO> update(@PathVariable Long id,
                                             @Valid @RequestBody AdminWorkOrderSaveDTO dto) {
        return Result.success(workOrderAdminService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workOrderAdminService.delete(id);
        return Result.success();
    }
}
