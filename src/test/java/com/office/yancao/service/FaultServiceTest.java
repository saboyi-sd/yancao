package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.office.yancao.dto.FaultRespList;
import com.office.yancao.dto.FaultUpDto;
import com.office.yancao.entity.FaultReport;
import com.office.yancao.entity.User;
import com.office.yancao.mapper.FaultImageMapper;
import com.office.yancao.mapper.FaultReportMapper;
import com.office.yancao.mapper.PositionLineRuleMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class FaultServiceTest {

    @Mock
    private FaultReportMapper faultReportMapper;

    @Mock
    private FaultImageMapper faultImageMapper;

    @Mock
    private PositionLineRuleMapper positionLineRuleMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private FaultService faultService;

    @AfterEach
    public void tearDown() {
        CurrentUserContext.clear();
        PageHelper.clearPage();
    }

    @Test
    public void teamLeaderOnlySeesOwnTeamScope() {
        User leader = user(2L, "USER", "甲班", "班长");
        leader.setClassId(1L);
        CurrentUserContext.setUserId(leader.getId());
        when(userMapper.getUsersById(leader.getId())).thenReturn(leader);
        when(faultReportMapper.selectVisibleFaults("", 2L, false, 1L, false, false))
                .thenReturn(Collections.singletonList(new FaultRespList()));

        faultService.faultListByType("", 1, 10);

        verify(faultReportMapper).selectVisibleFaults("", 2L, false, 1L, false, false);
    }

    @Test
    public void electricianOnlyGetsElectricalDisciplineScope() {
        User electrician = user(3L, "USER", "电工班", "成员");
        CurrentUserContext.setUserId(electrician.getId());
        when(userMapper.getUsersById(electrician.getId())).thenReturn(electrician);
        when(faultReportMapper.selectVisibleFaults("device", 3L, false, null, true, false))
                .thenReturn(Collections.singletonList(new FaultRespList()));

        faultService.faultListByType("device", 1, 10);

        verify(faultReportMapper).selectVisibleFaults("device", 3L, false, null, true, false);
    }

    @Test
    public void mechanicAliasGetsMechanicalDisciplineScope() {
        User mechanic = user(5L, "USER", "机修班", "成员");
        CurrentUserContext.setUserId(mechanic.getId());
        when(userMapper.getUsersById(mechanic.getId())).thenReturn(mechanic);
        when(faultReportMapper.selectVisibleFaults("device", 5L, false, null, false, true))
                .thenReturn(Collections.singletonList(new FaultRespList()));

        faultService.faultListByType("device", 1, 10);

        verify(faultReportMapper).selectVisibleFaults("device", 5L, false, null, false, true);
    }

    @Test
    public void firstReceiverIsSavedWhenAcceptingDeviceFault() {
        User electrician = user(3L, "USER", "电工班", "成员");
        CurrentUserContext.setUserId(electrician.getId());
        when(userMapper.getUsersById(electrician.getId())).thenReturn(electrician);

        FaultReport fault = new FaultReport();
        fault.setId(10L);
        fault.setType("electrical,mechanical");
        fault.setStatus("reported");
        when(faultReportMapper.findById(10L)).thenReturn(fault);
        when(faultReportMapper.updateToGet(10L, "acknowledged", 3L)).thenReturn(1);

        FaultUpDto request = new FaultUpDto();
        request.setFaultId(10L);
        request.setStatus("acknowledged");

        assertTrue(faultService.markAsArrived(request));
        verify(faultReportMapper).updateToGet(10L, "acknowledged", 3L);
    }

    @Test
    public void ordinaryUserCannotHandleAnotherUsersQualityFault() {
        User employee = user(4L, "USER", "甲班", "成员");
        CurrentUserContext.setUserId(employee.getId());
        when(userMapper.getUsersById(employee.getId())).thenReturn(employee);

        FaultReport fault = new FaultReport();
        fault.setId(11L);
        fault.setType("produce");
        fault.setStatus("reported");
        fault.setReporterId(99L);
        when(faultReportMapper.findById(11L)).thenReturn(fault);

        FaultUpDto request = new FaultUpDto();
        request.setFaultId(11L);
        request.setStatus("progress");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faultService.markAdminArrived(request)
        );
        assertEquals(403, exception.getCode());
    }

    @Test
    public void teamLeaderCannotHandleAnotherTeamsQualityFault() {
        User leader = user(2L, "USER", "甲班", "班长");
        leader.setClassId(1L);
        CurrentUserContext.setUserId(leader.getId());
        when(userMapper.getUsersById(leader.getId())).thenReturn(leader);

        User reporter = user(9L, "USER", "乙班", "成员");
        reporter.setClassId(2L);
        when(userMapper.getUsersById(9L)).thenReturn(reporter);

        FaultReport fault = new FaultReport();
        fault.setId(12L);
        fault.setType("produce");
        fault.setStatus("reported");
        fault.setReporterId(9L);
        when(faultReportMapper.findById(12L)).thenReturn(fault);

        FaultUpDto request = new FaultUpDto();
        request.setFaultId(12L);
        request.setStatus("progress");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faultService.markAdminArrived(request)
        );
        assertEquals(403, exception.getCode());
    }

    private User user(Long id, String role, String classes, String classRole) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setClasses(classes);
        user.setClassRole(classRole);
        user.setStatus(1);
        return user;
    }
}
