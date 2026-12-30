package com.office.yancao.service;

import com.office.yancao.entity.DottleBag;
import com.office.yancao.entity.DottleBatch;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 残烟丝标识单 Word 导出。
 * 每袋一张标识单：标题 + 编号（批次号-袋序号）+ 6 列表格（牌号/重量/剥制日期/过期日期/接收日期/班组）。
 */
@Service
@RequiredArgsConstructor
public class DottleWordService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy年MM月dd日");
    private static final String[] HEADERS = {"牌号", "重量(kg)", "剥制日期", "过期日期", "接收日期", "班组"};

    public byte[] generate(DottleBatch batch, List<DottleBag> bags) {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            int total = (bags == null || bags.isEmpty()) ? 1 : bags.size();
            for (int i = 0; i < total; i++) {
                DottleBag bag = (bags == null || bags.isEmpty()) ? null : bags.get(i);
                renderLabel(document, batch, bag);
                if (i < total - 1) {
                    XWPFParagraph pageBreak = document.createParagraph();
                    pageBreak.createRun().addBreak(BreakType.PAGE);
                }
            }
            document.write(output);
            return output.toByteArray();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "生成残烟丝标识单Word失败");
        }
    }

    private void renderLabel(XWPFDocument document, DottleBatch batch, DottleBag bag) {
        XWPFParagraph title = document.createParagraph();
        title.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun titleRun = title.createRun();
        titleRun.setText("残烟丝标识单");
        titleRun.setBold(true);
        titleRun.setFontSize(16);
        titleRun.setFontFamily("宋体");

        XWPFParagraph no = document.createParagraph();
        no.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun noRun = no.createRun();
        String labelNo = bag == null ? "1-1" : bag.getBoxNo() + "-" + bag.getBagInBox();
        noRun.setText("编号：" + labelNo);
        noRun.setFontSize(11);
        noRun.setFontFamily("宋体");

        XWPFTable table = document.createTable(2, HEADERS.length);
        table.setWidth("100%");
        for (int c = 0; c < HEADERS.length; c++) {
            setCell(table.getRow(0).getCell(c), HEADERS[c], true);
        }

        String brandName = batch.getBrandName() == null ? "" : batch.getBrandName();
        String weight = bag == null || bag.getBagWeightKg() == null
                ? formatWeight(batch.getNetWeightKg())
                : formatWeight(bag.getBagWeightKg());
        String peelDate = bag == null || bag.getPeelDate() == null
                ? "" : DATE_FORMATTER.format(bag.getPeelDate());
        String expireDate = bag == null || bag.getExpireDate() == null
                ? (batch.getExpireDate() == null ? "" : DATE_FORMATTER.format(batch.getExpireDate()))
                : DATE_FORMATTER.format(bag.getExpireDate());
        String receiveDate = bag == null || bag.getReceiveDate() == null
                ? (batch.getReceiveDate() == null ? "" : DATE_FORMATTER.format(batch.getReceiveDate()))
                : DATE_FORMATTER.format(bag.getReceiveDate());
        String shiftType = bag == null || bag.getShiftType() == null
                ? (batch.getShiftType() == null ? "" : batch.getShiftType())
                : bag.getShiftType();

        setCell(table.getRow(1).getCell(0), brandName, false);
        setCell(table.getRow(1).getCell(1), weight, false);
        setCell(table.getRow(1).getCell(2), peelDate, false);
        setCell(table.getRow(1).getCell(3), expireDate, false);
        setCell(table.getRow(1).getCell(4), receiveDate, false);
        setCell(table.getRow(1).getCell(5), shiftType, false);
    }

    private void setCell(XWPFTableCell cell, String text, boolean bold) {
        XWPFParagraph paragraph = cell.getParagraphs().isEmpty() ? cell.addParagraph() : cell.getParagraphs().get(0);
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = paragraph.createRun();
        run.setText(text == null ? "" : text);
        run.setBold(bold);
        run.setFontSize(10);
        run.setFontFamily("宋体");
        cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
    }

    private String formatWeight(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString();
    }
}
