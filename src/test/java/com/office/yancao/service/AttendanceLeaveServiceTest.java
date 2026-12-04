package com.office.yancao.service;

import com.office.yancao.dto.AttendanceLeaveApplyDTO;
import com.office.yancao.dto.AttendanceLeaveApproveDTO;
import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.entity.User;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.mapper.AttendanceLeaveApplyMapper;
import com.office.yancao.mapper.AttendanceLeaveApproveMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.untils.CurrentUserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AttendanceLeaveServiceTest {

    @Mock
    private AttendanceLeaveApplyMapper applyMapper;

    @Mock
    private AttendanceLeaveApproveMapper approveMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AttendanceAccessMapper attendanceAccessMapper;

    @Mock
    private AttendanceDayMapper attendanceDayMapper;

    @Mock
    private AttendanceEventMapper attendanceEventMapper;

    @InjectMocks
    private AttendanceLeaveService attendanceLeaveService;

    @AfterEach
    public void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    public void submitUsesCurrentUserAndCreatesTwoApprovalSteps() {
        CurrentUserContext.setUserId(3L);
        User user = new User();
        user.setId(3L);
        user.setUsername("测试员工");
        when(userMapper.getUsersById(3L)).thenReturn(user);
        when(attendanceAccessMapper.selectCurrentTeamIdForUser(3L)).thenReturn(3L);
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        when(attendanceAccessMapper.selectTeamById(3L)).thenReturn(team);
        when(applyMapper.countOverlapping(any(), any(), any())).thenReturn(0);
        when(applyMapper.insert(any(AttendanceLeaveApply.class))).thenAnswer(invocation -> {
            AttendanceLeaveApply apply = invocation.getArgument(0);
            apply.setId(11L);
            return 1;
        });

        AttendanceLeaveApplyDTO dto = new AttendanceLeaveApplyDTO();
        dto.setLeaveType("personal");
        dto.setStartTime(LocalDateTime.of(2026, 12, 4, 8, 0));
        dto.setEndTime(LocalDateTime.of(2026, 12, 4, 12, 0));

        assertEquals(11L, attendanceLeaveService.submitApply(dto));

        ArgumentCaptor<AttendanceLeaveApply> applyCaptor =
                ArgumentCaptor.forClass(AttendanceLeaveApply.class);
        verify(applyMapper).insert(applyCaptor.capture());
        assertEquals(3L, applyCaptor.getValue().getUserId());
        assertEquals("测试员工", applyCaptor.getValue().getUserName());
        assertEquals("甲班", applyCaptor.getValue().getGroupName());
        assertEquals("APPLYING", applyCaptor.getValue().getStatus());
        verify(approveMapper, times(2)).insert(any(AttendanceLeaveApprove.class));
    }

    @Test
    public void groupLeaderApprovalMovesApplicationToDeptStage() {
        CurrentUserContext.setUserId(2L);
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        when(attendanceAccessMapper.selectManagedTeams(2L))
                .thenReturn(Collections.singletonList(team));

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(11L);
        apply.setUserId(3L);
        apply.setUserName("测试员工");
        apply.setGroupName("甲班");
        apply.setStartTime(LocalDateTime.of(2026, 12, 4, 8, 0));
        apply.setEndTime(LocalDateTime.of(2026, 12, 4, 12, 0));
        apply.setStatus("APPLYING");
        when(applyMapper.selectById(11L)).thenReturn(apply);

        AttendanceLeaveApprove approval = new AttendanceLeaveApprove();
        approval.setId(21L);
        approval.setApplyId(11L);
        approval.setApproveRole("GROUP");
        approval.setApproveStatus("PENDING");
        when(approveMapper.findByApplyIdAndRole(11L, "GROUP")).thenReturn(approval);

        AttendanceLeaveApproveDTO dto = new AttendanceLeaveApproveDTO();
        dto.setApproveStatus("APPROVED");
        dto.setApproveOpinion("同意");

        when(attendanceAccessMapper.selectTeamIdForUser(3L, apply.getStartTime().toLocalDate()))
                .thenReturn(3L);
        when(attendanceAccessMapper.selectTeamById(3L)).thenReturn(team);
        when(attendanceDayMapper.selectByUserAndDate(3L, apply.getStartTime().toLocalDate()))
                .thenReturn(null);
        when(attendanceEventMapper.countVacationEventByLeaveId(11L, apply.getStartTime().toLocalDate()))
                .thenReturn(0);

        attendanceLeaveService.groupApprove(11L, dto);

        verify(approveMapper).update(approval);
        assertEquals("APPROVED", approval.getApproveStatus());
        assertEquals("APPLYING", apply.getStatus());
        verify(applyMapper).update(apply);
    }

    @Test
    public void groupApprovalChangesFullDayAttendanceToLeave() {
        CurrentUserContext.setUserId(1L);
        when(attendanceAccessMapper.selectSystemRole(1L)).thenReturn("ADMIN");

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(11L);
        apply.setUserId(3L);
        apply.setUserName("测试员工");
        apply.setGroupName("甲班");
        apply.setStartTime(LocalDateTime.of(2026, 12, 4, 8, 0));
        apply.setEndTime(LocalDateTime.of(2026, 12, 4, 16, 0));
        apply.setStatus("APPLYING");
        when(applyMapper.selectById(11L)).thenReturn(apply);

        AttendanceLeaveApprove groupApproval = new AttendanceLeaveApprove();
        groupApproval.setId(21L);
        groupApproval.setApplyId(11L);
        groupApproval.setApproveRole("GROUP");
        groupApproval.setApproveStatus("PENDING");
        when(approveMapper.findByApplyIdAndRole(11L, "GROUP")).thenReturn(groupApproval);

        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        when(attendanceAccessMapper.selectTeamIdForUser(3L, apply.getStartTime().toLocalDate()))
                .thenReturn(3L);
        when(attendanceAccessMapper.selectTeamById(3L)).thenReturn(team);
        when(attendanceDayMapper.selectByUserAndDate(3L, apply.getStartTime().toLocalDate()))
                .thenReturn(null);

        AttendanceLeaveApproveDTO dto = new AttendanceLeaveApproveDTO();
        dto.setApproveStatus("APPROVED");

        attendanceLeaveService.groupApprove(11L, dto);

        ArgumentCaptor<AttendanceDay> captor = ArgumentCaptor.forClass(AttendanceDay.class);
        verify(attendanceDayMapper).upsert(captor.capture());
        assertEquals("LEAVE", captor.getValue().getWorkStatus());
        assertEquals(0, captor.getValue().getAttendanceDays().compareTo(java.math.BigDecimal.ZERO));
        assertEquals(11L, captor.getValue().getLeaveApplyId());
        assertEquals("APPLYING", apply.getStatus());
    }

    @Test
    public void pendingGroupFallsBackToUserClassRoleWhenOrgRoleMissing() {
        CurrentUserContext.setUserId(2L);
        when(attendanceAccessMapper.selectSystemRole(2L)).thenReturn("USER");
        when(attendanceAccessMapper.selectManagedTeams(2L)).thenReturn(Collections.emptyList());
        User user = new User();
        user.setId(2L);
        user.setClasses("甲班");
        user.setClassRole("班长");
        when(userMapper.getUsersById(2L)).thenReturn(user);

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(30L);
        when(applyMapper.selectPendingApprovalsByGroup("甲班", "PENDING", "GROUP"))
                .thenReturn(Collections.singletonList(apply));

        assertEquals(1, attendanceLeaveService.getPendingGroupApprovals("PENDING").size());
    }

    @Test
    public void departmentRejectionRollsBackSynchronizedAttendance() {
        CurrentUserContext.setUserId(1L);
        when(attendanceAccessMapper.selectSystemRole(1L)).thenReturn("ADMIN");

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(11L);
        apply.setUserId(3L);
        apply.setStatus("APPLYING");
        when(applyMapper.selectById(11L)).thenReturn(apply);

        AttendanceLeaveApprove groupApproval = new AttendanceLeaveApprove();
        groupApproval.setApproveStatus("APPROVED");
        when(approveMapper.findByApplyIdAndRole(11L, "GROUP")).thenReturn(groupApproval);
        AttendanceLeaveApprove deptApproval = new AttendanceLeaveApprove();
        deptApproval.setId(22L);
        deptApproval.setApproveStatus("PENDING");
        when(approveMapper.findByApplyIdAndRole(11L, "DEPT")).thenReturn(deptApproval);

        AttendanceDay syncedDay = new AttendanceDay();
        syncedDay.setId(31L);
        syncedDay.setLeaveApplyId(11L);
        syncedDay.setWorkStatus("LEAVE");
        syncedDay.setAttendanceDays(BigDecimal.ZERO);
        syncedDay.setPreviousWorkStatus("WORK");
        syncedDay.setPreviousAttendanceDays(BigDecimal.ONE);
        syncedDay.setPreviousRemark("原备注");
        when(attendanceDayMapper.selectByLeaveApplyId(11L))
                .thenReturn(Collections.singletonList(syncedDay));

        AttendanceLeaveApproveDTO dto = new AttendanceLeaveApproveDTO();
        dto.setApproveStatus("REJECTED");

        attendanceLeaveService.deptApprove(11L, dto);

        ArgumentCaptor<AttendanceDay> captor = ArgumentCaptor.forClass(AttendanceDay.class);
        verify(attendanceDayMapper).upsert(captor.capture());
        assertEquals("WORK", captor.getValue().getWorkStatus());
        assertEquals(BigDecimal.ONE, captor.getValue().getAttendanceDays());
        assertEquals("原备注", captor.getValue().getRemark());
        verify(attendanceEventMapper).deleteByLeaveApplyId(11L);
        assertEquals("REJECTED", apply.getStatus());
    }

    @Test
    public void groupLeaderCanStillViewAndPrintAfterApproval() {
        CurrentUserContext.setUserId(2L);
        when(attendanceAccessMapper.selectSystemRole(2L)).thenReturn("USER");
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        when(attendanceAccessMapper.selectManagedTeams(2L))
                .thenReturn(Collections.singletonList(team));

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(11L);
        apply.setUserId(3L);
        apply.setGroupName("甲班");
        apply.setStatus("APPLYING");
        when(applyMapper.selectById(11L)).thenReturn(apply);

        AttendanceLeaveApprove groupApproval = new AttendanceLeaveApprove();
        groupApproval.setApproveRole("GROUP");
        groupApproval.setApproveStatus("APPROVED");
        AttendanceLeaveApprove deptApproval = new AttendanceLeaveApprove();
        deptApproval.setApproveRole("DEPT");
        deptApproval.setApproveStatus("PENDING");
        when(approveMapper.findByApplyId(11L))
                .thenReturn(Arrays.asList(groupApproval, deptApproval));

        AttendanceLeaveDetailDTO detail = attendanceLeaveService.getApplyDetail(11L);

        assertEquals(Boolean.FALSE, detail.getCanGroupApprove());
        assertEquals(Boolean.FALSE, detail.getCanDeptApprove());
        assertEquals("甲班", detail.getApply().getGroupName());
    }

    @Test
    public void simplifiedMiddleShiftUsesNextDayMidnight() {
        CurrentUserContext.setUserId(3L);
        User user = new User();
        user.setId(3L);
        user.setUsername("测试员工");
        when(userMapper.getUsersById(3L)).thenReturn(user);
        when(attendanceAccessMapper.selectCurrentTeamIdForUser(3L)).thenReturn(3L);
        AttendanceTeamDTO team = new AttendanceTeamDTO();
        team.setTeamId(3L);
        team.setTeamName("甲班");
        when(attendanceAccessMapper.selectTeamById(3L)).thenReturn(team);
        when(applyMapper.countOverlapping(any(), any(), any())).thenReturn(0);
        when(applyMapper.insert(any(AttendanceLeaveApply.class))).thenAnswer(invocation -> {
            AttendanceLeaveApply apply = invocation.getArgument(0);
            apply.setId(31L);
            return 1;
        });

        AttendanceLeaveApplyDTO dto = new AttendanceLeaveApplyDTO();
        dto.setLeaveType("personal");
        dto.setLeaveShiftType("MID");
        dto.setStartDate(LocalDate.of(2026, 12, 6));
        dto.setEndDate(LocalDate.of(2026, 12, 6));

        attendanceLeaveService.submitApply(dto);

        ArgumentCaptor<AttendanceLeaveApply> captor =
                ArgumentCaptor.forClass(AttendanceLeaveApply.class);
        verify(applyMapper).insert(captor.capture());
        assertEquals("MID", captor.getValue().getLeaveShiftType());
        assertEquals(LocalDateTime.of(2026, 12, 6, 16, 0), captor.getValue().getStartTime());
        assertEquals(LocalDateTime.of(2026, 12, 7, 0, 0), captor.getValue().getEndTime());
    }
}
