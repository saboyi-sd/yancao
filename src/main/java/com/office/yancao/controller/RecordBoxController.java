package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.BoxRecordDetailDTO;
import com.office.yancao.dto.BoxRecordContextDTO;
import com.office.yancao.dto.BoxRecordListDTO;
import com.office.yancao.dto.BoxSettlementQueryDTO;
import com.office.yancao.dto.RecordSubmitReqDTO;
import com.office.yancao.entity.DailyShiftRecord;
import com.office.yancao.service.ShiftRecordService;
import com.office.yancao.untils.JwtUtil;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/recordBox")
@RequiredArgsConstructor
public class RecordBoxController {

    private final ShiftRecordService recordService;
    private final JwtUtil jwtUtil;

    @PostMapping("/save")
    public Result<Void> submit(@RequestBody RecordSubmitReqDTO dto, HttpServletRequest request) {
        Long operatorId = resolveCurrentUserId(request);
        if (operatorId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            recordService.submitRecord(dto, operatorId);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("保存失败");
        }
    }

    @GetMapping("/get")
    public Result<DailyShiftRecord> selectByBoxDate(HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        return Result.success(recordService.selectByDateAndShift());
    }

    @GetMapping("/settlement")
    public Result<PageInfo<BoxRecordListDTO>> selectBoxSettlementRecords(
            @RequestParam(required = false) String classes,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            BoxSettlementQueryDTO queryDTO = new BoxSettlementQueryDTO();
            queryDTO.setClasses(classes);
            queryDTO.setStartDate(parseDate(startDate));
            queryDTO.setEndDate(parseDate(endDate));
            queryDTO.setPage(page);
            queryDTO.setPageSize(pageSize);
            return Result.success(recordService.selectBoxSettlementRecords(queryDTO));
        } catch (Exception e) {
            return Result.fail("查询箱皮记录失败");
        }
    }

    @GetMapping("/settlement/{id}")
    public Result<BoxRecordDetailDTO> getSettlementDetail(
            @PathVariable Long id,
            HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(recordService.getSettlementDetail(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(404, e.getMessage());
        }
    }

    @GetMapping("/context")
    public Result<BoxRecordContextDTO> getRecordContext(
            @RequestParam String date,
            HttpServletRequest request) {
        Long operatorId = resolveCurrentUserId(request);
        if (operatorId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(recordService.getRecordContext(
                    operatorId,
                    parseDate(date)
            ));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping("/settlement/previous")
    public Result<DailyShiftRecord> getPreviousRecord(
            @RequestParam String classes,
            @RequestParam String date,
            HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(recordService.getPreviousRecord(classes, parseDate(date)));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PostMapping("/settlement")
    public Result<Long> createSettlement(
            @RequestBody RecordSubmitReqDTO dto,
            HttpServletRequest request) {
        Long operatorId = resolveCurrentUserId(request);
        if (operatorId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(recordService.createSettlement(dto, operatorId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("新增箱皮记录失败");
        }
    }

    @PutMapping("/settlement/{id}")
    public Result<Void> updateSettlement(
            @PathVariable Long id,
            @RequestBody RecordSubmitReqDTO dto,
            HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            recordService.updateSettlement(id, dto);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("修改箱皮记录失败");
        }
    }

    @DeleteMapping("/settlement/{id}")
    public Result<Void> deleteSettlement(
            @PathVariable Long id,
            HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            recordService.deleteSettlement(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("删除箱皮记录失败");
        }
    }

    private Long resolveCurrentUserId(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        try {
            return Long.valueOf(jwtUtil.getUserIdFromToken(token));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("日期格式必须为 yyyy-MM-dd");
        }
    }
}
