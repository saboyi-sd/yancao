package com.office.yancao.controller.admin;

import com.office.yancao.dto.TobaccoInventorySaveDTO;
import com.office.yancao.dto.TobaccoInventoryContextDTO;
import com.office.yancao.entity.admin.TobaccoInventory;
import com.office.yancao.service.admin.TobaccoInventoryService;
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
import java.util.Map;

@RestController
@RequestMapping("/api/tobacco-inventory")
@RequiredArgsConstructor
public class TobaccoInventoryController {

    private final TobaccoInventoryService tobaccoInventoryService;
    private final JwtUtil jwtUtil;

    @GetMapping("/recent-twenty-days")
    public Result<Map<String, Object>> getRecentTwentyDaysData(HttpServletRequest request) {
        if (resolveCurrentUserId(request) == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.getRecentTwentyDaysData());
        } catch (Exception e) {
            return Result.fail("查询失败");
        }
    }

    @PostMapping("/save")
    public Result<Long> createShellRecord(
            @RequestBody TobaccoInventorySaveDTO dto,
            HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.saveShellRecord(dto, userId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("保存失败");
        }
    }

    @PutMapping("/{id}")
    public Result<Long> updateShellRecord(
            @PathVariable Long id,
            @RequestBody TobaccoInventorySaveDTO dto,
            HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.updateShellRecord(id, dto, userId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("更新失败");
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteShellRecord(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            tobaccoInventoryService.deleteShellRecord(id, userId);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("删除失败");
        }
    }

    @GetMapping("/getRecent")
    public Result<TobaccoInventory> selectByInventory(HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.selectByInventory(userId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping("/previous")
    public Result<TobaccoInventory> selectPrevious(
            @RequestParam String date,
            @RequestParam String shift,
            HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.selectPrevious(
                    userId,
                    parseDate(date),
                    shift
            ));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping("/context")
    public Result<TobaccoInventoryContextDTO> getRecordContext(
            @RequestParam String date,
            @RequestParam String shift,
            HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        try {
            return Result.success(tobaccoInventoryService.getRecordContext(
                    userId,
                    parseDate(date),
                    shift
            ));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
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
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("日期格式必须为 yyyy-MM-dd");
        }
    }
}
