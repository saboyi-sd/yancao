package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.AttendanceBatchSaveDTO;
import com.office.yancao.dto.admin.AttendanceDayQueryDTO;
import com.office.yancao.dto.admin.AttendanceDaySaveDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMemberAssignmentDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceDayService {

    private final AttendanceDayMapper attendanceDayMapper;
    private final AttendanceAccessService attendanceAccessService;

    public List<AttendanceTeamDTO> teams() {
        return attendanceAccessService.accessibleTeams();
    }

    public List<AttendanceMemberDTO> members(Long teamId) {
        return attendanceAccessService.teamMembers(teamId);
    }

    public List<AttendanceMemberAssignmentDTO> memberAssignments(Long teamId) {
        return attendanceAccessService.teamMemberAssignments(teamId);
    }

    public List<AttendanceDay> query(AttendanceDayQueryDTO query) {
        if (query == null) {
            query = new AttendanceDayQueryDTO();
        }
        validateDateRange(query.getStartDate(), query.getEndDate());
        if (query.getTeamId() == null) {
            List<AttendanceTeamDTO> teams = attendanceAccessService.accessibleTeams();
            if (teams.size() == 1) {
                query.setTeamId(teams.get(0).getTeamId());
            } else {
                throw new BusinessException(400, "请选择班组");
            }
        }
        attendanceAccessService.requireViewTeam(query.getTeamId());
        return attendanceDayMapper.selectByQuery(query);
    }

    public AttendanceDay getById(Long id) {
        AttendanceDay day = attendanceDayMapper.selectById(id);
        if (day == null) {
            throw new BusinessException(404, "考勤记录不存在");
        }
        attendanceAccessService.requireViewTeam(day.getTeamId());
        return day;
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchSave(AttendanceBatchSaveDTO request) {
        AttendanceTeamDTO team = attendanceAccessService.requireEditTeam(request.getTeamId());
        Long currentUserId = attendanceAccessService.currentUserId();
        if (request.getRecords().size() > 2000) {
            throw new BusinessException(400, "单次最多保存2000条考勤记录");
        }

        int count = 0;
        for (AttendanceDaySaveDTO item : request.getRecords()) {
            validateItem(item);
            AttendanceMemberDTO member =
                    attendanceAccessService.requireMember(team.getTeamId(), item.getUserId());

            BigDecimal attendanceDays = AttendanceDomainConstants.resolveAttendanceDays(
                    item.getWorkStatus(), item.getAttendanceUnit());

            AttendanceDay day = new AttendanceDay();
            day.setUserId(member.getUserId());
            day.setUserName(member.getUserName());
            day.setTeamId(team.getTeamId());
            day.setGroupName(team.getTeamName());
            day.setAttendanceDate(item.getAttendanceDate());
            day.setShiftType(item.getShiftType());
            day.setWorkStatus(item.getWorkStatus());
            day.setAttendanceDays(attendanceDays);
            day.setRemark(trimToNull(item.getRemark()));
            day.setCreateBy(currentUserId);
            day.setUpdatedBy(currentUserId);
            attendanceDayMapper.upsert(day);
            count++;
        }
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceDay update(Long id, AttendanceDaySaveDTO item) {
        AttendanceDay existing = attendanceDayMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "考勤记录不存在");
        }
        AttendanceTeamDTO team = attendanceAccessService.requireEditTeam(existing.getTeamId());
        if (!existing.getUserId().equals(item.getUserId())
                || !existing.getAttendanceDate().equals(item.getAttendanceDate())) {
            throw new BusinessException(400, "编辑考勤时不能修改员工或考勤日期");
        }
        validateItem(item);
        AttendanceMemberDTO member = attendanceAccessService.requireMember(team.getTeamId(), item.getUserId());

        existing.setUserId(member.getUserId());
        existing.setUserName(member.getUserName());
        existing.setTeamId(team.getTeamId());
        existing.setGroupName(team.getTeamName());
        existing.setAttendanceDate(item.getAttendanceDate());
        existing.setShiftType(item.getShiftType());
        existing.setWorkStatus(item.getWorkStatus());
        existing.setAttendanceDays(AttendanceDomainConstants.resolveAttendanceDays(
                item.getWorkStatus(), item.getAttendanceUnit()));
        existing.setRemark(trimToNull(item.getRemark()));
        existing.setUpdatedBy(attendanceAccessService.currentUserId());
        attendanceDayMapper.upsert(existing);
        return attendanceDayMapper.selectByUserAndDate(existing.getUserId(), existing.getAttendanceDate());
    }

    private void validateItem(AttendanceDaySaveDTO item) {
        if (!AttendanceDomainConstants.SHIFT_TYPES.contains(item.getShiftType())) {
            throw new BusinessException(400, "班次只能为DAY、MID或NIGHT");
        }
        if (!AttendanceDomainConstants.WORK_STATUSES.contains(item.getWorkStatus())) {
            throw new BusinessException(400, "考勤状态不合法");
        }
        if (AttendanceDomainConstants.STATUS_WORK.equals(item.getWorkStatus())
                || AttendanceDomainConstants.STATUS_DUTY.equals(item.getWorkStatus())) {
            if (!AttendanceDomainConstants.ATTENDANCE_FULL_DAY.equals(item.getAttendanceUnit())
                    && !AttendanceDomainConstants.ATTENDANCE_HALF_DAY.equals(item.getAttendanceUnit())) {
                throw new BusinessException(400, "正常或值班必须选择全天或半天");
            }
        } else {
            item.setAttendanceUnit(AttendanceDomainConstants.ATTENDANCE_NONE);
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BusinessException(400, "请选择考勤日期范围");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(400, "结束日期不能早于开始日期");
        }
        if (startDate.plusDays(62).isBefore(endDate)) {
            throw new BusinessException(400, "单次查询范围不能超过62天");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
