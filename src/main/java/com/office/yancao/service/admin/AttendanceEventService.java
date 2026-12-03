package com.office.yancao.service.admin;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.admin.AttendanceEventExportRow;
import com.office.yancao.dto.admin.AttendanceEventBatchItemDTO;
import com.office.yancao.dto.admin.AttendanceEventBatchSaveDTO;
import com.office.yancao.dto.admin.AttendanceEventQueryDTO;
import com.office.yancao.dto.admin.AttendanceEventSaveDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.entity.admin.AttendanceEvent;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceEventService {

    private final AttendanceEventMapper attendanceEventMapper;
    private final AttendanceDayMapper attendanceDayMapper;
    private final AttendanceAccessService attendanceAccessService;

    public PageInfo<AttendanceEvent> query(AttendanceEventQueryDTO query) {
        if (query == null) {
            query = new AttendanceEventQueryDTO();
        }
        if (query.getTeamId() == null) {
            throw new BusinessException(400, "请选择班组");
        }
        attendanceAccessService.requireViewTeam(query.getTeamId());
        validateDateRange(query.getStartDate(), query.getEndDate());
        if (query.getPageNum() == null || query.getPageNum() < 1) {
            query.setPageNum(1);
        }
        if (query.getPageSize() == null || query.getPageSize() < 1 || query.getPageSize() > 200) {
            query.setPageSize(20);
        }

        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return new PageInfo<>(attendanceEventMapper.selectByQuery(query));
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceEvent create(AttendanceEventSaveDTO dto) {
        AttendanceTeamDTO team = attendanceAccessService.requireEditTeam(dto.getTeamId());
        AttendanceMemberDTO member =
                attendanceAccessService.requireMember(team.getTeamId(), dto.getUserId());
        validate(dto);

        Long currentUserId = attendanceAccessService.currentUserId();
        AttendanceEvent event = buildEvent(dto, team, member);
        event.setCreateBy(currentUserId);
        event.setUpdatedBy(currentUserId);
        attendanceEventMapper.insert(event);
        return attendanceEventMapper.selectById(event.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchCreate(AttendanceEventBatchSaveDTO request) {
        AttendanceTeamDTO team = attendanceAccessService.requireEditTeam(request.getTeamId());
        if (request.getRecords().size() > 2000) {
            throw new BusinessException(400, "单次最多保存2000条延点离岗明细");
        }
        Long currentUserId = attendanceAccessService.currentUserId();
        int count = 0;
        for (AttendanceEventBatchItemDTO item : request.getRecords()) {
            AttendanceMemberDTO member =
                    attendanceAccessService.requireMember(team.getTeamId(), item.getUserId());
            validateBatchItem(item);
            AttendanceEvent event = buildEvent(item, team, member);
            event.setCreateBy(currentUserId);
            event.setUpdatedBy(currentUserId);
            attendanceEventMapper.insert(event);
            count++;
        }
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceEvent update(Long id, AttendanceEventSaveDTO dto) {
        AttendanceEvent existing = attendanceEventMapper.selectById(id);
        if (existing == null || Integer.valueOf(1).equals(existing.getVoidFlag())) {
            throw new BusinessException(404, "延点离岗明细不存在");
        }
        attendanceAccessService.requireEditTeam(existing.getTeamId());
        AttendanceTeamDTO team = attendanceAccessService.requireEditTeam(dto.getTeamId());
        AttendanceMemberDTO member =
                attendanceAccessService.requireMember(team.getTeamId(), dto.getUserId());
        validate(dto);

        AttendanceEvent event = buildEvent(dto, team, member);
        event.setId(id);
        event.setUpdatedBy(attendanceAccessService.currentUserId());
        if (attendanceEventMapper.update(event) == 0) {
            throw new BusinessException(409, "明细已变更，请刷新后重试");
        }
        return attendanceEventMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean voidEvent(Long id) {
        AttendanceEvent existing = attendanceEventMapper.selectById(id);
        if (existing == null || Integer.valueOf(1).equals(existing.getVoidFlag())) {
            throw new BusinessException(404, "延点离岗明细不存在");
        }
        attendanceAccessService.requireEditTeam(existing.getTeamId());
        return attendanceEventMapper.voidById(id, attendanceAccessService.currentUserId()) > 0;
    }

    public List<AttendanceEventExportRow> exportRows(Long teamId,
                                                     LocalDate startDate,
                                                     LocalDate endDate) {
        AttendanceTeamDTO team = attendanceAccessService.requireViewTeam(teamId);
        validateDateRange(startDate, endDate);
        List<AttendanceEvent> events = attendanceEventMapper.selectForExport(teamId, startDate, endDate);
        List<AttendanceEventExportRow> rows = new ArrayList<>();
        for (AttendanceEvent event : events) {
            AttendanceEventExportRow row = new AttendanceEventExportRow();
            row.setUserName(event.getUserName());
            row.setTeamName(team.getTeamName());
            row.setAttendanceDate(event.getAttendanceDate());
            row.setShiftType(shiftName(event.getShiftType()));
            row.setEventType(eventName(event.getEventType()));
            row.setStartTime(event.getStartTime());
            row.setEndTime(event.getEndTime());
            row.setDurationHours(event.getDurationHours());
            row.setRemark(event.getRemark());
            rows.add(row);
        }
        return rows;
    }

    private AttendanceEvent buildEvent(AttendanceEventSaveDTO dto,
                                       AttendanceTeamDTO team,
                                       AttendanceMemberDTO member) {
        AttendanceDay attendanceDay =
                attendanceDayMapper.selectByUserAndDate(dto.getUserId(), dto.getAttendanceDate());
        BigDecimal durationHours = AttendanceDomainConstants.calculateDurationHours(
                dto.getStartTime(), dto.getEndTime());

        AttendanceEvent event = new AttendanceEvent();
        event.setAttendanceDayId(attendanceDay == null ? null : attendanceDay.getId());
        event.setUserId(member.getUserId());
        event.setUserName(member.getUserName());
        event.setTeamId(team.getTeamId());
        event.setGroupName(team.getTeamName());
        event.setAttendanceDate(dto.getAttendanceDate());
        event.setShiftType(dto.getShiftType());
        event.setEventType(dto.getEventType());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setDurationHours(durationHours);
        event.setRemark(trimToNull(dto.getRemark()));
        event.setVoidFlag(0);
        return event;
    }

    private AttendanceEvent buildEvent(AttendanceEventBatchItemDTO dto,
                                       AttendanceTeamDTO team,
                                       AttendanceMemberDTO member) {
        AttendanceDay attendanceDay =
                attendanceDayMapper.selectByUserAndDate(dto.getUserId(), dto.getAttendanceDate());
        BigDecimal durationHours = AttendanceDomainConstants.calculateDurationHours(
                dto.getStartTime(), dto.getEndTime());

        AttendanceEvent event = new AttendanceEvent();
        event.setAttendanceDayId(attendanceDay == null ? null : attendanceDay.getId());
        event.setUserId(member.getUserId());
        event.setUserName(member.getUserName());
        event.setTeamId(team.getTeamId());
        event.setGroupName(team.getTeamName());
        event.setAttendanceDate(dto.getAttendanceDate());
        event.setShiftType(dto.getShiftType());
        event.setEventType(dto.getEventType());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setDurationHours(durationHours);
        event.setRemark(trimToNull(dto.getRemark()));
        event.setVoidFlag(0);
        return event;
    }

    private void validate(AttendanceEventSaveDTO dto) {
        if (!AttendanceDomainConstants.SHIFT_TYPES.contains(dto.getShiftType())) {
            throw new BusinessException(400, "班次只能为DAY、MID或NIGHT");
        }
        if (!AttendanceDomainConstants.EVENT_TYPES.contains(dto.getEventType())) {
            throw new BusinessException(400, "明细类型不合法");
        }
        try {
            AttendanceDomainConstants.calculateDurationHours(dto.getStartTime(), dto.getEndTime());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
    }

    private void validateBatchItem(AttendanceEventBatchItemDTO dto) {
        if (!AttendanceDomainConstants.SHIFT_TYPES.contains(dto.getShiftType())) {
            throw new BusinessException(400, "班次只能为DAY、MID或NIGHT");
        }
        if (!AttendanceDomainConstants.EVENT_EXTEND.equals(dto.getEventType())
                && !AttendanceDomainConstants.EVENT_TEMP_LEAVE.equals(dto.getEventType())) {
            throw new BusinessException(400, "批量明细只能选择延点或离岗");
        }
        try {
            AttendanceDomainConstants.calculateDurationHours(dto.getStartTime(), dto.getEndTime());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BusinessException(400, "请选择日期范围");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(400, "结束日期不能早于开始日期");
        }
        if (startDate.plusDays(366).isBefore(endDate)) {
            throw new BusinessException(400, "单次查询范围不能超过一年");
        }
    }

    private String shiftName(String shiftType) {
        if (AttendanceDomainConstants.SHIFT_DAY.equals(shiftType)) {
            return "白班";
        }
        if (AttendanceDomainConstants.SHIFT_MID.equals(shiftType)) {
            return "中班";
        }
        if (AttendanceDomainConstants.SHIFT_NIGHT.equals(shiftType)) {
            return "夜班";
        }
        return shiftType;
    }

    private String eventName(String eventType) {
        if (AttendanceDomainConstants.EVENT_EXTEND.equals(eventType)) {
            return "延点";
        }
        if (AttendanceDomainConstants.EVENT_TEMP_LEAVE.equals(eventType)) {
            return "离岗";
        }
        if (AttendanceDomainConstants.EVENT_VACATION.equals(eventType)) {
            return "请假";
        }
        return eventType;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
