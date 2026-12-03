package com.office.yancao.controller;


import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.FaultReportDTO;
import com.office.yancao.dto.FaultRespList;

import com.office.yancao.dto.FaultUpDto;
import com.office.yancao.service.FaultService;
import com.office.yancao.untils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/fault")
public class FaultController {

    @Autowired
    private FaultService faultService;

    /**
     * 提交报警（支持图片上传）
     */
    @PostMapping("/report")
    public Result<Long> reportFault(@Valid @RequestBody FaultReportDTO faultReportDTO) {
        return Result.success(faultService.createFaultReport(faultReportDTO));
    }

    /**
     * 设备异常接收、到场和完成
     */
    @PostMapping("/repair")
    public Result<Boolean> markAsArrived(@Valid @RequestBody FaultUpDto faultUpDto) {
        return Result.success(faultService.markAsArrived(faultUpDto));
    }


    /**
     * 获取报警详情
     */
    @GetMapping("/detail")
    public Result<FaultReportDTO> getDetail(@RequestParam Long id) {
        return Result.success(faultService.getFaultDetail(id));
    }

    /**
     * 获取当前登录用户可见的异常列表
     */
    @GetMapping("/faultListByType")
    public Result<PageInfo<FaultRespList>> faultList(
            @RequestParam(required = false, defaultValue = "") String faultType,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(faultService.faultListByType(faultType, pageNum, pageSize));
    }

    @GetMapping("/line-options")
    public Result<List<String>> lineOptions() {
        return Result.success(faultService.getLineOptions());
    }

    /**
     * 质量异常接收和完成
     */
    @PostMapping("/arrive")
    public Result<Boolean> markAdminArrived(@Valid @RequestBody FaultUpDto faultUpDto) {
        return Result.success(faultService.markAdminArrived(faultUpDto));
    }
}
