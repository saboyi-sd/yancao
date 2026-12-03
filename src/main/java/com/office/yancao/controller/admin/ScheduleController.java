package com.office.yancao.controller.admin;

import com.office.yancao.dto.admin.GenerateScheduleDTO;
import com.office.yancao.dto.admin.ScheduleDaySaveDTO;
import com.office.yancao.dto.admin.ShiftScheduleVO;
import com.office.yancao.entity.admin.ShiftSchedule;
import com.office.yancao.service.admin.ScheduleService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
@Slf4j
public class ScheduleController {

    private final ScheduleService scheduleService;

    // 更新剩余本月排版
    @PostMapping("/update-remaining")
    public Result<Void> generateMonthlySchedule(@RequestBody GenerateScheduleDTO generateScheduleDTO) {
        try {
            scheduleService.updateRemainingSchedule(generateScheduleDTO);
            return Result.success();
        } catch (Exception e) {
            log.error("调整剩余排班失败，参数：{}", generateScheduleDTO, e);
            return Result.fail("调整剩余排班失败");
        }
    }

    /**
     * 获取月度排班
     */
    @GetMapping("/month/{month}")
    public Result<List<ShiftScheduleVO>> getScheduleByMonth(@PathVariable String month) {
        try {
            List<ShiftScheduleVO> schedules = scheduleService.getScheduleByMonth(month);
            return Result.success(schedules);
        } catch (Exception e) {
            log.error("获取排班数据失败，月份：{}", month, e);
            return Result.fail("获取排班数据失败");
        }
    }

    /**
     * 生成月度排班
     */
    @PostMapping("/generate-monthly")
    public Result<Void> generateMonthlySchedule(@RequestParam(required = false) String month) {
        try {
            if (month == null || month.trim().isEmpty()) {
                scheduleService.generateMonthlySchedules();
            } else {
                scheduleService.generateMonthlySchedules(month);
            }
            return Result.success();
        } catch (Exception e) {
            log.error("生成月度排班失败，月份：{}", month, e);
            return Result.fail("生成月度排班失败");
        }
    }

    /**
     * 更新单日排班
     */
    @PutMapping("/daily")
    public Result<Void> updateDailySchedule(@RequestBody ShiftSchedule updateDTO) {
        try {
            scheduleService.updateDailySchedule(updateDTO);
            return Result.success();
        } catch (Exception e) {
            log.error("更新单日排班失败，参数：{}", updateDTO, e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }

    /**
     * 批量保存排班表。
     */
    @PostMapping("/batch")
    public Result<Integer> saveSchedules(@Valid @RequestBody List<ScheduleDaySaveDTO> days) {
        try {
            return Result.success(scheduleService.saveSchedules(days));
        } catch (Exception e) {
            log.error("批量保存排班失败，天数：{}", days == null ? 0 : days.size(), e);
            return Result.fail("保存排班失败: " + e.getMessage());
        }
    }

}
