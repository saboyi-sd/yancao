package com.office.yancao.untils;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.office.yancao.dto.admin.AttendanceEventExportRow;
import com.office.yancao.dto.admin.AttendanceMonthExportRow;
import com.office.yancao.dto.admin.AttendanceMonthSummaryVO;
import com.office.yancao.untils.handler.AttendanceCellColorHandler;
import com.office.yancao.untils.handler.AttendanceDailyCellColorHandler;
import com.office.yancao.untils.handler.AttendanceSheetStyleHandler;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Slf4j
public final class ExportExcelUtil {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ExportExcelUtil() {
    }

    public static void exportMonthAttendance(HttpServletResponse response,
                                              String fileName,
                                              String yearMonth,
                                              List<AttendanceMonthSummaryVO> summaryRows,
                                              List<AttendanceMonthExportRow> dailyRows,
                                              List<AttendanceEventExportRow> eventRows) {
        try {
            prepareResponse(response, fileName);
            YearMonth month = YearMonth.parse(yearMonth);
            List<LocalDate> dates = monthDates(month);

            try (ServletOutputStream outputStream = response.getOutputStream()) {
                ExcelWriter writer = EasyExcel.write(outputStream)
                        .autoCloseStream(false)
                        .build();

                WriteSheet dailySheet = EasyExcel.writerSheet(0, "考勤明细")
                        .head(buildDailyHead(dates))
                        .registerWriteHandler(new AttendanceCellColorHandler())
                        .registerWriteHandler(new AttendanceDailyCellColorHandler(dailyRows, dates))
                        .registerWriteHandler(new AttendanceSheetStyleHandler(2, true))
                        .build();
                writer.write(buildDailyData(dailyRows, dates), dailySheet);

                WriteSheet summarySheet = EasyExcel.writerSheet(1, "月度汇总")
                        .head(buildSummaryHead())
                        .registerWriteHandler(new AttendanceCellColorHandler())
                        .registerWriteHandler(new AttendanceSheetStyleHandler(3, false))
                        .build();
                writer.write(buildSummaryData(summaryRows), summarySheet);

                WriteSheet eventSheet = EasyExcel.writerSheet(2, "延点离岗明细")
                        .head(buildEventHead())
                        .registerWriteHandler(new AttendanceCellColorHandler())
                        .registerWriteHandler(new AttendanceSheetStyleHandler(3, true))
                        .build();
                writer.write(buildEventData(eventRows), eventSheet);

                writer.finish();
                outputStream.flush();
            }
        } catch (IOException e) {
            log.error("导出考勤Excel失败", e);
            throw new RuntimeException("导出Excel失败: " + e.getMessage());
        }
    }

    private static void prepareResponse(HttpServletResponse response, String fileName)
            throws UnsupportedEncodingException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encoded + ".xlsx");
    }

    private static List<LocalDate> monthDates(YearMonth month) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate date = month.atDay(1);
        while (!date.isAfter(month.atEndOfMonth())) {
            dates.add(date);
            date = date.plusDays(1);
        }
        return dates;
    }

    private static List<List<String>> buildSummaryHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Arrays.asList("序号"));
        head.add(Arrays.asList("姓名"));
        head.add(Arrays.asList("班组"));
        head.add(Arrays.asList("白班天数"));
        head.add(Arrays.asList("中班天数"));
        head.add(Arrays.asList("总出勤天数"));
        head.add(Arrays.asList("延点小时"));
        head.add(Arrays.asList("离岗小时"));
        head.add(Arrays.asList("请假小时"));
        return head;
    }

    private static List<List<String>> buildDailyHead(List<LocalDate> dates) {
        List<List<String>> head = new ArrayList<>();
        head.add(Arrays.asList("序号"));
        head.add(Arrays.asList("姓名"));
        for (LocalDate date : dates) {
            head.add(Arrays.asList(dateHeader(date)));
        }
        head.add(Arrays.asList("延点"));
        head.add(Arrays.asList("小计"));
        head.add(Arrays.asList("夜餐"));
        return head;
    }

    private static List<List<String>> buildEventHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Arrays.asList("序号"));
        head.add(Arrays.asList("姓名"));
        head.add(Arrays.asList("班组"));
        head.add(Arrays.asList("考勤日期"));
        head.add(Arrays.asList("班次"));
        head.add(Arrays.asList("类型"));
        head.add(Arrays.asList("开始时间"));
        head.add(Arrays.asList("结束时间"));
        head.add(Arrays.asList("时长小时"));
        head.add(Arrays.asList("原因"));
        return head;
    }

    private static List<List<Object>> buildSummaryData(List<AttendanceMonthSummaryVO> rows) {
        List<List<Object>> data = new ArrayList<>();
        int index = 1;
        for (AttendanceMonthSummaryVO row : rows) {
            List<Object> line = new ArrayList<>();
            line.add(index++);
            line.add(row.getUserName());
            line.add(row.getTeamName());
            line.add(value(row.getDayShiftDays()));
            line.add(value(row.getMiddleShiftDays()));
            line.add(value(row.getTotalWorkDays()));
            line.add(value(row.getExtendHours()));
            line.add(value(row.getTempLeaveHours()));
            line.add(value(row.getVacationHours()));
            data.add(line);
        }
        return data;
    }

    private static List<List<Object>> buildDailyData(List<AttendanceMonthExportRow> rows,
                                                     List<LocalDate> dates) {
        List<List<Object>> data = new ArrayList<>();
        int index = 1;
        for (AttendanceMonthExportRow row : rows) {
            List<Object> line = new ArrayList<>();
            line.add(index++);
            line.add(row.getUserName());
            for (LocalDate date : dates) {
                line.add(dailyCellValue(row.getDailyMarks().get(date)));
            }
            line.add(value(row.getExtendHours()));
            line.add(value(row.getTotalWorkDays()));
            line.add(value(row.getMiddleShiftDays()));
            data.add(line);
        }
        return data;
    }

    private static List<List<Object>> buildEventData(List<AttendanceEventExportRow> rows) {
        List<List<Object>> data = new ArrayList<>();
        int index = 1;
        for (AttendanceEventExportRow row : rows) {
            List<Object> line = new ArrayList<>();
            line.add(index++);
            line.add(row.getUserName());
            line.add(row.getTeamName());
            line.add(row.getAttendanceDate() == null ? "" : row.getAttendanceDate().toString());
            line.add(row.getShiftType());
            line.add(row.getEventType());
            line.add(row.getStartTime() == null ? "" : DATE_FORMATTER.format(row.getStartTime()));
            line.add(row.getEndTime() == null ? "" : DATE_FORMATTER.format(row.getEndTime()));
            line.add(value(row.getDurationHours()));
            line.add(row.getRemark() == null ? "" : row.getRemark());
            data.add(line);
        }
        return data;
    }

    private static BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String dateHeader(LocalDate date) {
        String weekday = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.CHINA);
        return String.format("%d日\n%s", date.getDayOfMonth(), weekday);
    }

    private static String dailyCellValue(String mark) {
        if (mark == null || "休".equals(mark) || "未录".equals(mark)) {
            return "";
        }
        if ("白".equals(mark) || "中".equals(mark)) {
            return "1";
        }
        if ("白半".equals(mark) || "中半".equals(mark)) {
            return "0.5";
        }
        return mark;
    }
}
