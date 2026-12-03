package com.office.yancao.controller.admin;

import com.office.yancao.dto.admin.AttendanceEventExportRow;
import com.office.yancao.dto.admin.AttendanceMonthExportBundleDTO;
import com.office.yancao.dto.admin.AttendanceMonthSummaryVO;
import com.office.yancao.dto.admin.AttendanceSummaryQueryDTO;
import com.office.yancao.service.admin.AttendanceEventService;
import com.office.yancao.service.admin.AttendanceSummaryService;
import com.office.yancao.untils.ExportExcelUtil;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
@Validated
public class AttendanceSummaryController {

    private final AttendanceSummaryService attendanceSummaryService;
    private final AttendanceEventService attendanceEventService;

    @GetMapping("/summary")
    public Result<List<AttendanceMonthSummaryVO>> summary(
            @Valid AttendanceSummaryQueryDTO query) {
        return Result.success(attendanceSummaryService.summary(query));
    }

    @GetMapping("/export/month")
    public void exportMonth(@RequestParam Long teamId,
                            @RequestParam(required = false) String yearMonth,
                            HttpServletResponse response) {
        String month = yearMonth == null || yearMonth.trim().isEmpty()
                ? YearMonth.now().toString()
                : yearMonth.trim();
        AttendanceMonthExportBundleDTO bundle =
                attendanceSummaryService.exportBundle(teamId, month);
        YearMonth target = YearMonth.parse(month);
        List<AttendanceEventExportRow> eventRows = attendanceEventService.exportRows(
                teamId, target.atDay(1), target.atEndOfMonth());
        String fileName = "考勤报表_" + teamId + "_" + month;
        ExportExcelUtil.exportMonthAttendance(
                response, fileName, month,
                bundle.getSummaryRows(), bundle.getDailyRows(), eventRows);
    }
}
