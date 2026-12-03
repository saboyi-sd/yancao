package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.AttendanceEventBatchItemDTO;
import com.office.yancao.dto.admin.AttendanceEventBatchSaveDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceEvent;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AttendanceEventServiceTest {

    @Mock
    private AttendanceEventMapper attendanceEventMapper;

    @Mock
    private AttendanceDayMapper attendanceDayMapper;

    @Mock
    private AttendanceAccessService attendanceAccessService;

    @InjectMocks
    private AttendanceEventService attendanceEventService;

    @Test
    public void batchExtensionCalculatesOneAndHalfHours() {
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        team.setCanEdit(true);
        AttendanceMemberDTO member = new AttendanceMemberDTO();
        member.setUserId(2L);
        member.setUserName("测试班长");

        when(attendanceAccessService.requireEditTeam(3L)).thenReturn(team);
        when(attendanceAccessService.currentUserId()).thenReturn(1L);
        when(attendanceAccessService.requireMember(3L, 2L)).thenReturn(member);
        when(attendanceDayMapper.selectByUserAndDate(2L, LocalDate.of(2026, 12, 2)))
                .thenReturn(null);

        AttendanceEventBatchItemDTO item = new AttendanceEventBatchItemDTO();
        item.setUserId(2L);
        item.setAttendanceDate(LocalDate.of(2026, 12, 2));
        item.setShiftType("DAY");
        item.setEventType("EXTEND");
        item.setStartTime(LocalDateTime.of(2026, 12, 2, 20, 0));
        item.setEndTime(LocalDateTime.of(2026, 12, 2, 21, 30));

        AttendanceEventBatchSaveDTO request = new AttendanceEventBatchSaveDTO();
        request.setTeamId(3L);
        request.setRecords(Collections.singletonList(item));

        assertEquals(1, attendanceEventService.batchCreate(request));

        ArgumentCaptor<AttendanceEvent> captor = ArgumentCaptor.forClass(AttendanceEvent.class);
        verify(attendanceEventMapper).insert(captor.capture());
        assertEquals(new BigDecimal("1.50"), captor.getValue().getDurationHours());
        assertEquals("EXTEND", captor.getValue().getEventType());
    }
}
