package com.office.yancao.mapper.admin;

import com.office.yancao.dto.admin.AttendanceDayQueryDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AttendanceDayMapper {

    AttendanceDay selectById(@Param("id") Long id);

    AttendanceDay selectByUserAndDate(@Param("userId") Long userId,
                                     @Param("attendanceDate") LocalDate attendanceDate);

    List<AttendanceDay> selectByQuery(@Param("query") AttendanceDayQueryDTO query);

    List<AttendanceDay> selectByLeaveApplyId(@Param("leaveApplyId") Long leaveApplyId);

    int upsert(AttendanceDay attendanceDay);

    int deleteById(@Param("id") Long id);
}
