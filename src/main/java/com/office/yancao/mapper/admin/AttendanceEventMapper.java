package com.office.yancao.mapper.admin;

import com.office.yancao.dto.admin.AttendanceEventMonthlyTotalDTO;
import com.office.yancao.dto.admin.AttendanceEventQueryDTO;
import com.office.yancao.entity.admin.AttendanceEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AttendanceEventMapper {

    AttendanceEvent selectById(@Param("id") Long id);

    List<AttendanceEvent> selectByQuery(@Param("query") AttendanceEventQueryDTO query);

    List<AttendanceEvent> selectForExport(@Param("teamId") Long teamId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

    List<AttendanceEventMonthlyTotalDTO> selectMonthlyTotals(@Param("teamId") Long teamId,
                                                             @Param("startDate") LocalDate startDate,
                                                             @Param("endDate") LocalDate endDate);

    int insert(AttendanceEvent attendanceEvent);

    int countVacationEvent(@Param("userId") Long userId,
                           @Param("attendanceDate") LocalDate attendanceDate,
                           @Param("startTime") LocalDateTime startTime,
                           @Param("endTime") LocalDateTime endTime);

    int countVacationEventByLeaveId(@Param("leaveApplyId") Long leaveApplyId,
                                    @Param("attendanceDate") LocalDate attendanceDate);

    int deleteByLeaveApplyId(@Param("leaveApplyId") Long leaveApplyId);

    int update(AttendanceEvent attendanceEvent);

    int voidById(@Param("id") Long id, @Param("updatedBy") Long updatedBy);
}
