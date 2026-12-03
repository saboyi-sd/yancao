package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.AttendanceDayQueryDTO;
import com.office.yancao.dto.admin.AttendanceEventMonthlyTotalDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMonthExportBundleDTO;
import com.office.yancao.dto.admin.AttendanceMonthExportRow;
import com.office.yancao.dto.admin.AttendanceMonthSummaryVO;
import com.office.yancao.dto.admin.AttendanceSummaryQueryDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.entity.admin.AttendanceMonthSummary;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import com.office.yancao.mapper.admin.AttendanceMonthSummaryMapper;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceSummaryService {

    private final AttendanceDayMapper attendanceDayMapper;
    private final AttendanceEventMapper attendanceEventMapper;
    private final AttendanceMonthSummaryMapper attendanceMonthSummaryMapper;
    private final AttendanceAccessMapper attendanceAccessMapper;
    private final AttendanceAccessService attendanceAccessService;

    public List<AttendanceMonthSummaryVO> summary(AttendanceSummaryQueryDTO query) {
        if (query == null) {
            query = new AttendanceSummaryQueryDTO();
        }
        if (query.getTeamId() == null) {
            throw new BusinessException(400, "请选择班组");
        }
        AttendanceTeamDTO team = attendanceAccessService.requireViewTeam(query.getTeamId());
        String yearMonth = normalizeYearMonth(query.getYearMonth());
        List<AttendanceMonthSummaryVO> result = calculateAndPersist(team, yearMonth);
        if (query.getKeyword() == null || query.getKeyword().trim().isEmpty()) {
            return result;
        }
        String keyword = query.getKeyword().trim();
        List<AttendanceMonthSummaryVO> filtered = new ArrayList<>();
        for (AttendanceMonthSummaryVO item : result) {
            if (item.getUserName() != null && item.getUserName().contains(keyword)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    public List<AttendanceMonthExportRow> exportRows(Long teamId, String yearMonthValue) {
        AttendanceTeamDTO team = attendanceAccessService.requireViewTeam(teamId);
        String yearMonth = normalizeYearMonth(yearMonthValue);
        return calculateExportRows(team, yearMonth, calculateAndPersist(team, yearMonth));
    }

    public AttendanceMonthExportBundleDTO exportBundle(Long teamId, String yearMonthValue) {
        AttendanceTeamDTO team = attendanceAccessService.requireViewTeam(teamId);
        String yearMonth = normalizeYearMonth(yearMonthValue);
        List<AttendanceMonthSummaryVO> summaries = calculateAndPersist(team, yearMonth);
        AttendanceMonthExportBundleDTO bundle = new AttendanceMonthExportBundleDTO();
        bundle.setSummaryRows(summaries);
        bundle.setDailyRows(calculateExportRows(team, yearMonth, summaries));
        return bundle;
    }

    @Transactional(rollbackFor = Exception.class)
    public void performDailyUpdate(String yearMonthValue) {
        String yearMonth = normalizeYearMonth(yearMonthValue);
        for (AttendanceTeamDTO team : attendanceAccessMapper.selectAllTeams()) {
            calculateAndPersist(team, yearMonth);
        }
    }

    private List<AttendanceMonthSummaryVO> calculateAndPersist(AttendanceTeamDTO team,
                                                               String yearMonth) {
        YearMonth month = YearMonth.parse(yearMonth);
        LocalDate startDate = month.atDay(1);
        LocalDate endDate = month.atEndOfMonth();

        Map<Long, AttendanceMemberDTO> members = memberMap(team.getTeamId());
        List<AttendanceDay> days = selectDays(team.getTeamId(), startDate, endDate);
        Map<Long, AttendanceEventMonthlyTotalDTO> eventTotals = eventTotals(
                team.getTeamId(), startDate, endDate);

        Map<Long, AttendanceMonthSummaryVO> summaries = new LinkedHashMap<>();
        for (AttendanceMemberDTO member : members.values()) {
            AttendanceMonthSummaryVO vo = newSummary(member.getUserId(), member.getUserName(), team, yearMonth);
            summaries.put(member.getUserId(), vo);
        }

        for (AttendanceDay day : days) {
            AttendanceMonthSummaryVO vo = summaries.get(day.getUserId());
            if (vo == null) {
                vo = newSummary(day.getUserId(), day.getUserName(), team, yearMonth);
                summaries.put(day.getUserId(), vo);
            }
            BigDecimal attendanceDays = safe(day.getAttendanceDays());
            if (AttendanceDomainConstants.STATUS_WORK.equals(day.getWorkStatus())
                    || AttendanceDomainConstants.STATUS_DUTY.equals(day.getWorkStatus())) {
                if (AttendanceDomainConstants.SHIFT_MID.equals(
                        AttendanceDomainConstants.shiftCategory(day.getShiftType()))) {
                    // 夜班也进入中班统计。
                    vo.setMiddleShiftDays(vo.getMiddleShiftDays().add(attendanceDays));
                } else {
                    vo.setDayShiftDays(vo.getDayShiftDays().add(attendanceDays));
                }
                vo.setTotalWorkDays(vo.getTotalWorkDays().add(attendanceDays));
            }
        }

        for (AttendanceMonthSummaryVO vo : summaries.values()) {
            AttendanceEventMonthlyTotalDTO totals = eventTotals.get(vo.getUserId());
            if (totals != null) {
                vo.setExtendHours(safe(totals.getExtendHours()));
                vo.setTempLeaveHours(safe(totals.getTempLeaveHours()));
                vo.setVacationHours(safe(totals.getVacationHours()));
            }
        }

        attendanceMonthSummaryMapper.deleteByTeamAndMonth(team.getTeamId(), yearMonth);
        List<AttendanceMonthSummary> entities = new ArrayList<>();
        for (AttendanceMonthSummaryVO vo : summaries.values()) {
            entities.add(toEntity(vo));
        }
        if (!entities.isEmpty()) {
            attendanceMonthSummaryMapper.insertBatch(entities);
        }
        return new ArrayList<>(summaries.values());
    }

    private List<AttendanceMonthExportRow> calculateExportRows(AttendanceTeamDTO team,
                                                               String yearMonth,
                                                               List<AttendanceMonthSummaryVO> summaries) {
        YearMonth month = YearMonth.parse(yearMonth);
        LocalDate startDate = month.atDay(1);
        LocalDate endDate = month.atEndOfMonth();
        Map<Long, AttendanceMonthSummaryVO> summaryMap = new LinkedHashMap<>();
        for (AttendanceMonthSummaryVO summary : summaries) {
            summaryMap.put(summary.getUserId(), summary);
        }

        Map<Long, AttendanceMonthExportRow> rows = new LinkedHashMap<>();
        for (AttendanceMonthSummaryVO summary : summaries) {
            AttendanceMonthExportRow row = new AttendanceMonthExportRow();
            row.setUserName(summary.getUserName());
            row.setTeamName(summary.getTeamName());
            row.setDayShiftDays(summary.getDayShiftDays());
            row.setMiddleShiftDays(summary.getMiddleShiftDays());
            row.setTotalWorkDays(summary.getTotalWorkDays());
            row.setExtendHours(summary.getExtendHours());
            LocalDate date = startDate;
            while (!date.isAfter(endDate)) {
                row.getDailyMarks().put(date, "");
                date = date.plusDays(1);
            }
            rows.put(summary.getUserId(), row);
        }

        for (AttendanceDay day : selectDays(team.getTeamId(), startDate, endDate)) {
            AttendanceMonthExportRow row = rows.get(day.getUserId());
            if (row == null) {
                row = new AttendanceMonthExportRow();
                row.setUserName(day.getUserName());
                row.setTeamName(team.getTeamName());
                AttendanceMonthSummaryVO summary = summaryMap.get(day.getUserId());
                if (summary != null) {
                    row.setDayShiftDays(summary.getDayShiftDays());
                    row.setMiddleShiftDays(summary.getMiddleShiftDays());
                    row.setTotalWorkDays(summary.getTotalWorkDays());
                    row.setExtendHours(summary.getExtendHours());
                }
                rows.put(day.getUserId(), row);
            }
            row.getDailyMarks().put(day.getAttendanceDate(), dailyMark(day));
        }
        return new ArrayList<>(rows.values());
    }

    private Map<Long, AttendanceMemberDTO> memberMap(Long teamId) {
        Map<Long, AttendanceMemberDTO> result = new LinkedHashMap<>();
        for (AttendanceMemberDTO member : attendanceAccessMapper.selectTeamMembers(teamId)) {
            result.put(member.getUserId(), member);
        }
        return result;
    }

    private List<AttendanceDay> selectDays(Long teamId, LocalDate startDate, LocalDate endDate) {
        AttendanceDayQueryDTO query = new AttendanceDayQueryDTO();
        query.setTeamId(teamId);
        query.setStartDate(startDate);
        query.setEndDate(endDate);
        return attendanceDayMapper.selectByQuery(query);
    }

    private Map<Long, AttendanceEventMonthlyTotalDTO> eventTotals(Long teamId,
                                                                  LocalDate startDate,
                                                                  LocalDate endDate) {
        Map<Long, AttendanceEventMonthlyTotalDTO> result = new LinkedHashMap<>();
        for (AttendanceEventMonthlyTotalDTO total :
                attendanceEventMapper.selectMonthlyTotals(teamId, startDate, endDate)) {
            result.put(total.getUserId(), total);
        }
        return result;
    }

    private AttendanceMonthSummaryVO newSummary(Long userId,
                                                String userName,
                                                AttendanceTeamDTO team,
                                                String yearMonth) {
        AttendanceMonthSummaryVO vo = new AttendanceMonthSummaryVO();
        vo.setUserId(userId);
        vo.setUserName(userName);
        vo.setTeamId(team.getTeamId());
        vo.setTeamName(team.getTeamName());
        vo.setYearMonth(yearMonth);
        return vo;
    }

    private AttendanceMonthSummary toEntity(AttendanceMonthSummaryVO vo) {
        AttendanceMonthSummary entity = new AttendanceMonthSummary();
        entity.setUserId(vo.getUserId());
        entity.setUserName(vo.getUserName());
        entity.setTeamId(vo.getTeamId());
        entity.setGroupName(vo.getTeamName());
        entity.setYearMonths(vo.getYearMonth());
        entity.setWorkDays(vo.getTotalWorkDays());
        entity.setDayShiftDays(vo.getDayShiftDays());
        entity.setMiddleShiftDays(vo.getMiddleShiftDays());
        entity.setExtendHours(vo.getExtendHours());
        entity.setLeaveHours(vo.getTempLeaveHours());
        entity.setVacationHours(vo.getVacationHours());
        entity.setNetHours(vo.getExtendHours().subtract(vo.getTempLeaveHours()));
        entity.setCarryOverHours(BigDecimal.ZERO);
        entity.setSettleFlag(0);
        return entity;
    }

    private String dailyMark(AttendanceDay day) {
        if (AttendanceDomainConstants.STATUS_LEAVE.equals(day.getWorkStatus())) {
            return "假";
        }
        if (AttendanceDomainConstants.STATUS_ABSENT.equals(day.getWorkStatus())) {
            return "缺";
        }
        if (AttendanceDomainConstants.STATUS_REST.equals(day.getWorkStatus())) {
            return "休";
        }
        if (AttendanceDomainConstants.STATUS_DUTY.equals(day.getWorkStatus())) {
            return "值";
        }
        boolean halfDay = safe(day.getAttendanceDays()).compareTo(new BigDecimal("0.50")) == 0;
        String category = AttendanceDomainConstants.shiftCategory(day.getShiftType());
        if (AttendanceDomainConstants.SHIFT_MID.equals(category)) {
            return halfDay ? "中半" : "中";
        }
        return halfDay ? "白半" : "白";
    }

    private String normalizeYearMonth(String value) {
        if (value == null || value.trim().isEmpty()) {
            return YearMonth.now().toString();
        }
        try {
            return YearMonth.parse(value.trim()).toString();
        } catch (RuntimeException e) {
            throw new BusinessException(400, "月份格式必须为yyyy-MM");
        }
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
