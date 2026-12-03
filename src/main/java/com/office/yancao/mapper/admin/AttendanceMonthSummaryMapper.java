package com.office.yancao.mapper.admin;

import com.office.yancao.entity.admin.AttendanceMonthSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AttendanceMonthSummaryMapper {

    int deleteByTeamAndMonth(@Param("teamId") Long teamId,
                             @Param("yearMonths") String yearMonths);

    int insertBatch(@Param("list") List<AttendanceMonthSummary> list);
}
