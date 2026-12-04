package com.office.yancao.service;

import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.entity.User;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceLeaveWordService {

    private static final String TEMPLATE_PATH = "templates/employee-leave-form.docx";
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm");
    private static final DateTimeFormatter APPROVAL_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy年MM月dd日");
    private static final Map<String, String> LEAVE_TYPE_NAMES = createLeaveTypeNames();

    private final AttendanceAccessMapper attendanceAccessMapper;
    private final AttendanceDayMapper attendanceDayMapper;
    private final UserMapper userMapper;

    public byte[] generate(AttendanceLeaveDetailDTO detail) {
        AttendanceLeaveApply apply = detail.getApply();
        try (InputStream input = new ClassPathResource(TEMPLATE_PATH).getInputStream();
             XWPFDocument document = new XWPFDocument(input);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (document.getTables().isEmpty()) {
                throw new BusinessException(500, "请假单模板格式错误");
            }
            XWPFTable table = document.getTables().get(0);
            fillBasicInformation(table, apply);
            fillLeaveInformation(table, apply);
            fillApprovalInformation(table, detail.getApprovals());
            document.write(output);
            return output.toByteArray();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "生成请假单Word失败");
        }
    }

    private void fillBasicInformation(XWPFTable table, AttendanceLeaveApply apply) {
        setCellText(table.getRow(0).getCell(1), apply.getUserName(), false);
        setCellText(table.getRow(0).getCell(3), apply.getGroupName(), false);

        AttendeeInfo attendeeInfo = attendeeInfo(apply);
        setCellText(table.getRow(1).getCell(1), attendeeInfo.startWorkDate, false);
        setCellText(table.getRow(1).getCell(3), attendeeInfo.employeeId, false);
        setCellText(table.getRow(1).getCell(5), attendeeInfo.shiftName, false);
    }

    private void fillLeaveInformation(XWPFTable table, AttendanceLeaveApply apply) {
        long minutes = Duration.between(apply.getStartTime(), apply.getEndTime()).toMinutes();
        BigDecimal totalHours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        BigDecimal totalDays = totalHours.divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP);

        StringBuilder content = new StringBuilder();
        content.append("请假事由：")
                .append(apply.getRemark() == null || apply.getRemark().trim().isEmpty()
                        ? leaveTypeName(apply.getLeaveType()) : apply.getRemark())
                .append('\n');
        content.append("需请：").append(leaveTypeChecks(apply.getLeaveType())).append('\n');
        content.append("请假时间：自 ")
                .append(DATE_TIME_FORMATTER.format(apply.getStartTime()))
                .append(" 至 ")
                .append(DATE_TIME_FORMATTER.format(apply.getEndTime()))
                .append('\n');
        content.append("请假班次：").append(shiftName(apply.getLeaveShiftType())).append('\n');
        content.append("共 ").append(formatNumber(totalDays)).append(" 天 ")
                .append(formatNumber(totalHours)).append(" 小时\n");
        content.append("请假人：").append(apply.getUserName());
        setCellText(table.getRow(2).getCell(1), content.toString(), false);
    }

    private void fillApprovalInformation(XWPFTable table,
                                         List<AttendanceLeaveApprove> approvals) {
        AttendanceLeaveApprove groupApproval = findApproval(approvals, "GROUP");
        AttendanceLeaveApprove deptApproval = findApproval(approvals, "DEPT");
        setCellText(table.getRow(3).getCell(1), approvalText("班长/片区经理", groupApproval), false);
        setCellText(table.getRow(5).getCell(1), approvalText("部门负责人", deptApproval), false);
    }

    private AttendeeInfo attendeeInfo(AttendanceLeaveApply apply) {
        AttendeeInfo info = new AttendeeInfo();
        LocalDate date = apply.getStartTime().toLocalDate();
        Long teamId = attendanceAccessMapper.selectTeamIdForUser(apply.getUserId(), date);
        if (teamId == null) {
            teamId = attendanceAccessMapper.selectCurrentTeamIdForUser(apply.getUserId());
        }
        if (teamId != null) {
            AttendanceMemberDTO member =
                    attendanceAccessMapper.selectTeamMember(teamId, apply.getUserId());
            if (member != null) {
                info.employeeId = member.getEmployeeId();
            }
        }
        AttendanceDay day = attendanceDayMapper.selectByUserAndDate(apply.getUserId(), date);
        if (day != null) {
            info.shiftName = shiftName(day.getShiftType());
        }
        if (info.shiftName == null || info.shiftName.isEmpty()) {
            info.shiftName = shiftName(apply.getLeaveShiftType());
        }
        return info;
    }

    private String approvalText(String roleName, AttendanceLeaveApprove approval) {
        if (approval == null || "PENDING".equals(approval.getApproveStatus())) {
            return roleName + "：\n";
        }
        String approverName = approverName(approval.getApproveUser());
        StringBuilder text = new StringBuilder();
        text.append(roleName).append("：").append(approverName).append('\n');
        text.append("意见：").append(approval.getApproveOpinion() == null
                ? statusName(approval.getApproveStatus())
                : approval.getApproveOpinion()).append('\n');
        if (approval.getApproveTime() != null) {
            text.append("日期：").append(APPROVAL_TIME_FORMATTER.format(approval.getApproveTime()));
        }
        return text.toString();
    }

    private String approverName(Long userId) {
        if (userId == null) {
            return "";
        }
        User user = userMapper.getUsersById(userId);
        return user == null ? "审批人" : user.getUsername();
    }

    private AttendanceLeaveApprove findApproval(List<AttendanceLeaveApprove> approvals,
                                                 String role) {
        if (approvals == null) {
            return null;
        }
        for (AttendanceLeaveApprove approval : approvals) {
            if (role.equals(approval.getApproveRole())) {
                return approval;
            }
        }
        return null;
    }

    private void setCellText(XWPFTableCell cell, String text, boolean bold) {
        while (!cell.getParagraphs().isEmpty()) {
            cell.removeParagraph(0);
        }
        String[] lines = text == null ? new String[]{""} : text.split("\\n", -1);
        for (String line : lines) {
            XWPFParagraph paragraph = cell.addParagraph();
            paragraph.setAlignment(ParagraphAlignment.LEFT);
            paragraph.setSpacingBefore(0);
            paragraph.setSpacingAfter(0);
            XWPFRun run = paragraph.createRun();
            run.setText(line);
            run.setFontFamily("宋体");
            run.setFontSize(11);
            run.setBold(bold);
        }
        cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
    }

    private String leaveTypeChecks(String leaveType) {
        StringBuilder checks = new StringBuilder();
        int index = 0;
        for (Map.Entry<String, String> entry : LEAVE_TYPE_NAMES.entrySet()) {
            if (index++ > 0) {
                checks.append("  ");
            }
            checks.append(entry.getValue())
                    .append(entry.getKey().equals(leaveType) ? " √" : " □");
        }
        return checks.toString();
    }

    private String leaveTypeName(String leaveType) {
        return LEAVE_TYPE_NAMES.containsKey(leaveType) ? LEAVE_TYPE_NAMES.get(leaveType) : leaveType;
    }

    private String shiftName(String shiftType) {
        if ("DAY".equals(shiftType)) {
            return "白班";
        }
        if ("MID".equals(shiftType)) {
            return "中班";
        }
        if ("NIGHT".equals(shiftType)) {
            return "夜班";
        }
        return "";
    }

    private String statusName(String status) {
        if ("APPROVED".equals(status)) {
            return "同意";
        }
        if ("REJECTED".equals(status)) {
            return "不同意";
        }
        return "";
    }

    private String formatNumber(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static Map<String, String> createLeaveTypeNames() {
        Map<String, String> mapping = new LinkedHashMap<>();
        mapping.put("personal", "事假");
        mapping.put("sick", "病假");
        mapping.put("tanqin", "探亲假");
        mapping.put("bereavement", "丧假");
        mapping.put("marriage", "婚假");
        mapping.put("maternity", "产假");
        mapping.put("huli", "护理假");
        mapping.put("gongshang", "工伤假");
        mapping.put("annual", "年假");
        mapping.put("compensatory", "调休");
        mapping.put("other", "其他");
        return java.util.Collections.unmodifiableMap(mapping);
    }

    private static class AttendeeInfo {
        private String employeeId = "";
        private String startWorkDate = "";
        private String shiftName = "";
    }
}
