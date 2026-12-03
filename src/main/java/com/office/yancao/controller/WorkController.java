package com.office.yancao.controller;


import com.office.yancao.dto.WorkDTO;
import com.office.yancao.entity.Work;
import com.office.yancao.dto.WorkOrderDetailDTO;
import com.office.yancao.service.WorkService;
import com.office.yancao.service.WorkOrderService;
import com.office.yancao.untils.Result;
import com.office.yancao.entity.User;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/work")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;
    private final WorkOrderService workOrderService;
    private final UserMapper userMapper;

    /**
     * 保存工单
     */
    @PostMapping("/save")
    public Result<String> saveWork(@RequestBody WorkDTO work) {
        workOrderService.create(work);
        return Result.success("工单保存成功");
    }

    /**
     * 根据ID查询工单
     */
    @GetMapping("/today-work-orders")
    public Result<List<WorkOrderDetailDTO>> getTodayWorkOrders() {
        return Result.success(workOrderService.listCurrentWorkOrders());
    }

    /**
     * 查询所有工单
     */
    @GetMapping("/listAll")
    public Result<List<Work>> listAllWorks() {
        requireAdmin();
        List<Work> workList = workService.listAllWorks();
        return Result.success(workList);
    }

    /**
     * 根据用户ID查询工单
     */
    @GetMapping("/listByUserId")
    public Result<List<Work>> listWorksByUserId(@RequestParam Long userId) {
        User current = userMapper.getUsersById(CurrentUserContext.requireUserId());
        if (current == null || !"ADMIN".equalsIgnoreCase(current.getRole())) {
            if (!CurrentUserContext.requireUserId().equals(userId)) {
                throw new com.office.yancao.untils.BusinessException(403, "无权查看其他用户工单");
            }
        }
        List<Work> workList = workService.listWorksByUserId(userId);
        return Result.success(workList);
    }

    private void requireAdmin() {
        User current = userMapper.getUsersById(CurrentUserContext.requireUserId());
        if (current == null || !"ADMIN".equalsIgnoreCase(current.getRole())) {
            throw new com.office.yancao.untils.BusinessException(403, "仅管理员可以查看全部工单");
        }
    }

}
