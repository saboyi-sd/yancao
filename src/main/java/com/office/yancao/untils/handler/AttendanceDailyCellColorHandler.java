package com.office.yancao.untils.handler;

import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteTableHolder;
import com.office.yancao.dto.admin.AttendanceMonthExportRow;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 详细考勤Sheet按班次给日期单元格着色。
 */
public class AttendanceDailyCellColorHandler implements CellWriteHandler {

    private final List<AttendanceMonthExportRow> rows;
    private final List<LocalDate> dates;
    private final Map<Short, CellStyle> styleCache = new HashMap<>();

    public AttendanceDailyCellColorHandler(List<AttendanceMonthExportRow> rows,
                                           List<LocalDate> dates) {
        this.rows = rows;
        this.dates = dates;
    }

    @Override
    public void beforeCellCreate(WriteSheetHolder writeSheetHolder,
                                 WriteTableHolder writeTableHolder,
                                 org.apache.poi.ss.usermodel.Row row,
                                 Head head,
                                 Integer columnIndex,
                                 Integer relativeRowIndex,
                                 Boolean isHead) {
    }

    @Override
    public void afterCellCreate(WriteSheetHolder writeSheetHolder,
                                WriteTableHolder writeTableHolder,
                                Cell cell,
                                Head head,
                                Integer relativeRowIndex,
                                Boolean isHead) {
    }

    @Override
    public void afterCellDispose(WriteSheetHolder writeSheetHolder,
                                 WriteTableHolder writeTableHolder,
                                 List<WriteCellData<?>> cellDataList,
                                 Cell cell,
                                 Head head,
                                 Integer relativeRowIndex,
                                 Boolean isHead) {
        if (Boolean.TRUE.equals(isHead) || rows == null || dates == null) {
            return;
        }
        int columnIndex = cell.getColumnIndex();
        if (columnIndex < 2 || columnIndex >= 2 + dates.size()) {
            return;
        }
        int rowIndex = relativeRowIndex == null ? cell.getRowIndex() - 1 : relativeRowIndex;
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return;
        }

        LocalDate date = dates.get(columnIndex - 2);
        String mark = rows.get(rowIndex).getDailyMarks().get(date);
        Short color = colorFor(mark);
        if (color == null) {
            return;
        }

        Workbook workbook = writeSheetHolder.getSheet().getWorkbook();
        CellStyle style = styleCache.computeIfAbsent(color, key -> {
            CellStyle newStyle = workbook.createCellStyle();
            newStyle.cloneStyleFrom(cell.getCellStyle());
            newStyle.setFillForegroundColor(key);
            newStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            return newStyle;
        });
        cell.setCellStyle(style);
    }

    private Short colorFor(String mark) {
        if (mark == null || mark.isEmpty() || "休".equals(mark)) {
            return null;
        }
        if (mark.startsWith("白")) {
            return IndexedColors.LIGHT_GREEN.getIndex();
        }
        if (mark.startsWith("中")) {
            return IndexedColors.LIGHT_YELLOW.getIndex();
        }
        if ("值".equals(mark)) {
            return IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex();
        }
        if ("假".equals(mark)) {
            return IndexedColors.LIGHT_ORANGE.getIndex();
        }
        if ("缺".equals(mark)) {
            return IndexedColors.ROSE.getIndex();
        }
        return null;
    }
}
