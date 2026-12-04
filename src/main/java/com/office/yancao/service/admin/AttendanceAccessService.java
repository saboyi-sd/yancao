package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMemberAssignmentDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceAccessService {

    private final AttendanceAccessMapper attendanceAccessMapper;

    public Long currentUserId() {
        return CurrentUserContext.requireUserId();
    }

    public List<AttendanceTeamDTO> accessibleTeams() {
        Long userId = currentUserId();
        String systemRole = attendanceAccessMapper.selectSystemRole(userId);
        boolean admin = AttendanceDomainConstants.ROLE_ADMIN.equalsIgnoreCase(systemRole);
        boolean management = attendanceAccessMapper.countManagementRole(userId) > 0;

        if (admin || management) {
            List<AttendanceTeamDTO> teams = attendanceAccessMapper.selectAllTeams();
            for (AttendanceTeamDTO team : teams) {
                team.setCanEdit(admin);
            }
            return teams;
        }

        List<AttendanceTeamDTO> teams = attendanceAccessMapper.selectManagedTeams(userId);
        if (teams.isEmpty()) {
            throw new BusinessException(403, "当前账号没有考勤管理权限");
        }
        for (AttendanceTeamDTO team : teams) {
            team.setCanEdit(Boolean.TRUE);
        }
        return teams;
    }

    public AttendanceTeamDTO requireViewTeam(Long teamId) {
        if (teamId == null) {
            throw new BusinessException(400, "请选择班组");
        }
        for (AttendanceTeamDTO team : accessibleTeams()) {
            if (teamId.equals(team.getTeamId())) {
                return team;
            }
        }
        throw new BusinessException(403, "无权查看该班组考勤");
    }

    public AttendanceTeamDTO requireEditTeam(Long teamId) {
        AttendanceTeamDTO team = requireViewTeam(teamId);
        if (!Boolean.TRUE.equals(team.getCanEdit())) {
            throw new BusinessException(403, "当前账号无权维护该班组考勤");
        }
        return team;
    }

    public AttendanceMemberDTO requireMember(Long teamId, Long userId) {
        AttendanceMemberDTO member = attendanceAccessMapper.selectTeamMember(teamId, userId);
        if (member == null) {
            throw new BusinessException(400, "员工不属于所选班组");
        }
        return member;
    }

    public List<AttendanceMemberDTO> teamMembers(Long teamId) {
        requireViewTeam(teamId);
        return attendanceAccessMapper.selectTeamMembers(teamId);
    }

    public List<AttendanceMemberAssignmentDTO> teamMemberAssignments(Long teamId) {
        requireViewTeam(teamId);
        return attendanceAccessMapper.selectTeamMemberAssignments(teamId);
    }

    public Long resolveTeamIdForUser(Long userId, LocalDate attendanceDate) {
        if (userId == null || attendanceDate == null) {
            throw new BusinessException(400, "员工和考勤日期不能为空");
        }
        Long teamId = attendanceAccessMapper.selectTeamIdForUser(userId, attendanceDate);
        if (teamId == null) {
            teamId = attendanceAccessMapper.selectCurrentTeamIdForUser(userId);
        }
        if (teamId == null) {
            throw new BusinessException(409, "员工未关联有效班组");
        }
        return teamId;
    }

    public Map<Long, AttendanceMemberDTO> memberMap(Long teamId) {
        Map<Long, AttendanceMemberDTO> result = new LinkedHashMap<>();
        for (AttendanceMemberDTO member : teamMembers(teamId)) {
            result.put(member.getUserId(), member);
        }
        return result;
    }
}
