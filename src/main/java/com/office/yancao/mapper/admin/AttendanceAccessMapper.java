package com.office.yancao.mapper.admin;

import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMemberAssignmentDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AttendanceAccessMapper {

    String selectSystemRole(@Param("userId") Long userId);

    int countManagementRole(@Param("userId") Long userId);

    List<AttendanceTeamDTO> selectManagedTeams(@Param("userId") Long userId);

    List<AttendanceTeamDTO> selectAllTeams();

    AttendanceTeamDTO selectTeamById(@Param("teamId") Long teamId);

    List<AttendanceMemberDTO> selectTeamMembers(@Param("teamId") Long teamId);

    List<AttendanceMemberAssignmentDTO> selectTeamMemberAssignments(@Param("teamId") Long teamId);

    AttendanceMemberDTO selectTeamMember(@Param("teamId") Long teamId,
                                         @Param("userId") Long userId);

    Long selectTeamIdForUser(@Param("userId") Long userId,
                             @Param("attendanceDate") LocalDate attendanceDate);

    Long selectCurrentTeamIdForUser(@Param("userId") Long userId);
}
