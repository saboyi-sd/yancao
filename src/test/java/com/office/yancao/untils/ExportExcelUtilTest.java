package com.office.yancao.untils;

import com.office.yancao.dto.admin.AttendanceEventExportRow;
import com.office.yancao.dto.admin.AttendanceMonthExportRow;
import com.office.yancao.dto.admin.AttendanceMonthSummaryVO;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExportExcelUtilTest {

    @Test
    public void monthlyExportContainsSummaryDailyAndEventSheets() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        AttendanceMonthSummaryVO summary = new AttendanceMonthSummaryVO();
        summary.setUserName("张三");
        summary.setTeamName("甲班");
        summary.setDayShiftDays(new BigDecimal("1.00"));
        summary.setMiddleShiftDays(new BigDecimal("0.50"));
        summary.setTotalWorkDays(new BigDecimal("1.50"));
        summary.setExtendHours(new BigDecimal("2.50"));

        AttendanceMonthExportRow daily = new AttendanceMonthExportRow();
        daily.setUserName("张三");
        daily.setTeamName("甲班");
        daily.getDailyMarks().put(LocalDate.of(2026, 12, 1), "白");
        daily.getDailyMarks().put(LocalDate.of(2026, 12, 2), "中半");
        daily.setDayShiftDays(new BigDecimal("1.00"));
        daily.setMiddleShiftDays(new BigDecimal("0.50"));
        daily.setTotalWorkDays(new BigDecimal("1.50"));

        AttendanceEventExportRow event = new AttendanceEventExportRow();
        event.setUserName("张三");
        event.setTeamName("甲班");
        event.setAttendanceDate(LocalDate.of(2026, 12, 1));
        event.setShiftType("白班");
        event.setEventType("延点");
        event.setDurationHours(new BigDecimal("2.50"));

        ExportExcelUtil.exportMonthAttendance(
                response,
                "考勤报表",
                "2026-12",
                Collections.singletonList(summary),
                Collections.singletonList(daily),
                Collections.singletonList(event)
        );

        byte[] bytes = response.getContentAsByteArray();
        assertTrue(bytes.length > 0);
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertEquals(3, workbook.getNumberOfSheets());
            assertEquals("考勤明细", workbook.getSheetName(0));
            assertEquals("月度汇总", workbook.getSheetName(1));
            assertEquals("延点离岗明细", workbook.getSheetName(2));
            assertEquals("1", workbook.getSheet("考勤明细").getRow(1).getCell(2).getStringCellValue());
            assertEquals("0.5", workbook.getSheet("考勤明细").getRow(1).getCell(3).getStringCellValue());
            assertEquals("延点", workbook.getSheet("考勤明细").getRow(0).getCell(33).getStringCellValue());
            assertEquals("小计", workbook.getSheet("考勤明细").getRow(0).getCell(34).getStringCellValue());
            assertEquals("夜餐", workbook.getSheet("考勤明细").getRow(0).getCell(35).getStringCellValue());
            short dayColor = workbook.getSheet("考勤明细").getRow(1).getCell(2)
                    .getCellStyle().getFillForegroundColor();
            short middleColor = workbook.getSheet("考勤明细").getRow(1).getCell(3)
                    .getCellStyle().getFillForegroundColor();
            assertEquals(IndexedColors.LIGHT_GREEN.getIndex(), dayColor);
            assertEquals(IndexedColors.LIGHT_YELLOW.getIndex(), middleColor);
            assertNotEquals(dayColor, middleColor);
        }
    }
}
