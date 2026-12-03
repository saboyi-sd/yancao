package com.office.yancao.untils.handler;

import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteWorkbookHolder;
import org.apache.poi.ss.usermodel.Sheet;

public class AttendanceSheetStyleHandler implements SheetWriteHandler {

    private final int freezeColumns;
    private final boolean wideSheet;

    public AttendanceSheetStyleHandler(int freezeColumns, boolean wideSheet) {
        this.freezeColumns = freezeColumns;
        this.wideSheet = wideSheet;
    }

    @Override
    public void beforeSheetCreate(WriteWorkbookHolder writeWorkbookHolder,
                                  WriteSheetHolder writeSheetHolder) {
    }

    @Override
    public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder,
                                 WriteSheetHolder writeSheetHolder) {
        Sheet sheet = writeSheetHolder.getSheet();
        sheet.createFreezePane(freezeColumns, 1);
        sheet.getPrintSetup().setLandscape(wideSheet);
        int columnCount = wideSheet ? 40 : 12;
        for (int i = 0; i < columnCount; i++) {
            if (i < freezeColumns) {
                sheet.setColumnWidth(i, 14 * 256);
            } else if (wideSheet) {
                sheet.setColumnWidth(i, 8 * 256);
            } else {
                sheet.setColumnWidth(i, 12 * 256);
            }
        }
    }
}
