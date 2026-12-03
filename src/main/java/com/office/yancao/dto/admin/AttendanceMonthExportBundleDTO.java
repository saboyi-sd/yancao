package com.office.yancao.dto.admin;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AttendanceMonthExportBundleDTO {
    private List<AttendanceMonthSummaryVO> summaryRows = new ArrayList<>();
    private List<AttendanceMonthExportRow> dailyRows = new ArrayList<>();
}
