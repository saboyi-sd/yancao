package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.AttendanceDayQueryDTO;
import com.office.yancao.dto.admin.AttendanceEventMonthlyTotalDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMonthSummaryVO;
import com.office.yancao.dto.admin.AttendanceSummaryQueryDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import com.office.yancao.mapper.admin.AttendanceMonthSummaryMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AttendanceSummaryServiceTest {

    @Mock
    private AttendanceDayMapper attendanceDayMapper;

    @Mock
    private AttendanceEventMapper attendanceEventMapper;

    @Mock
    private AttendanceMonthSummaryMapper attendanceMonthSummaryMapper;

    @Mock
    private AttendanceAccessMapper attendanceAccessMapper;

    @Mock
    private AttendanceAccessService attendanceAccessService;

    @InjectMocks
    private AttendanceSummaryService attendanceSummaryService;

    @Test
    public void nightShiftAndHalfDayAreCountedInMiddleShiftDays() {
        AttendanceTeamDTO team = team();
        when(attendanceAccessService.requireViewTeam(3L)).thenReturn(team);
        when(attendanceAccessMapper.selectTeamMembers(3L))
                .thenReturn(Arrays.asList(member(1L, "张三"), member(2L, "李四")));
        when(attendanceDayMapper.selectByQuery(any(AttendanceDayQueryDTO.class)))
                .thenReturn(Arrays.asList(
                        day(1L, "张三", "DAY", "WORK", "1.00"),
                        day(2L, "李四", "NIGHT", "WORK", "0.50")
                ));

        AttendanceEventMonthlyTotalDTO totals = new AttendanceEventMonthlyTotalDTO();
        totals.setUserId(1L);
        totals.setExtendHours(new BigDecimal("2.50"));
        when(attendanceEventMapper.selectMonthlyTotals(eq(3L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.singletonList(totals));

        AttendanceSummaryQueryDTO query = new AttendanceSummaryQueryDTO();
        query.setTeamId(3L);
        query.setYearMonth("2026-12");

        List<AttendanceMonthSummaryVO> result = attendanceSummaryService.summary(query);

        assertEquals(2, result.size());
        assertEquals(new BigDecimal("1.00"), result.get(0).getDayShiftDays());
        assertEquals(new BigDecimal("0.50"), result.get(1).getMiddleShiftDays());
        assertEquals(new BigDecimal("2.50"), result.get(0).getExtendHours());
        verify(attendanceMonthSummaryMapper).deleteByTeamAndMonth(3L, "2026-12");

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(attendanceMonthSummaryMapper).insertBatch(captor.capture());
        assertEquals(2, captor.getValue().size());
    }

    private AttendanceTeamDTO team() {
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        team.setCanEdit(true);
        return team;
    }

    private AttendanceMemberDTO member(Long id, String name) {
        AttendanceMemberDTO member = new AttendanceMemberDTO();
        member.setUserId(id);
        member.setUserName(name);
        return member;
    }

    private AttendanceDay day(Long userId,
                              String userName,
                              String shiftType,
                              String workStatus,
                              String attendanceDays) {
        AttendanceDay day = new AttendanceDay();
        day.setUserId(userId);
        day.setUserName(userName);
        day.setAttendanceDate(LocalDate.of(2026, 12, 1));
        day.setShiftType(shiftType);
        day.setWorkStatus(workStatus);
        day.setAttendanceDays(new BigDecimal(attendanceDays));
        return day;
    }
}
