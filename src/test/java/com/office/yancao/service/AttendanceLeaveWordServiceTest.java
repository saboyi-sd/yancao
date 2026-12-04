package com.office.yancao.service;

import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.entity.User;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AttendanceLeaveWordServiceTest {

    @Mock
    private AttendanceAccessMapper attendanceAccessMapper;

    @Mock
    private AttendanceDayMapper attendanceDayMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AttendanceLeaveWordService attendanceLeaveWordService;

    @Test
    public void generatedWordContainsApplicationAndApprovalInformation() throws Exception {
        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setId(11L);
        apply.setUserId(3L);
        apply.setUserName("测试员工");
        apply.setGroupName("甲班");
        apply.setLeaveShiftType("DAY");
        apply.setLeaveType("personal");
        apply.setStartTime(LocalDateTime.of(2026, 12, 4, 8, 0));
        apply.setEndTime(LocalDateTime.of(2026, 12, 4, 12, 0));
        apply.setRemark("家中有事");
        apply.setStatus("APPROVED");

        when(attendanceAccessMapper.selectTeamIdForUser(3L, LocalDate.of(2026, 12, 4)))
                .thenReturn(3L);
        AttendanceMemberDTO member = new AttendanceMemberDTO();
        member.setEmployeeId("1003");
        when(attendanceAccessMapper.selectTeamMember(3L, 3L)).thenReturn(member);
        AttendanceDay day = new AttendanceDay();
        day.setShiftType("DAY");
        when(attendanceDayMapper.selectByUserAndDate(3L, LocalDate.of(2026, 12, 4)))
                .thenReturn(day);

        User leader = new User();
        leader.setUsername("测试班长");
        User director = new User();
        director.setUsername("测试主任");
        when(userMapper.getUsersById(2L)).thenReturn(leader);
        when(userMapper.getUsersById(1L)).thenReturn(director);

        AttendanceLeaveApprove group = approval("GROUP", 2L, "班长同意");
        AttendanceLeaveApprove dept = approval("DEPT", 1L, "主任同意");
        AttendanceLeaveDetailDTO detail = new AttendanceLeaveDetailDTO();
        detail.setApply(apply);
        detail.setApprovals(Arrays.asList(group, dept));

        byte[] bytes = attendanceLeaveWordService.generate(detail);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = document.getTables().get(0).getText();
            assertTrue(text.contains("测试员工"));
            assertTrue(text.contains("家中有事"));
            assertTrue(text.contains("事假 √"));
            assertTrue(text.contains("请假班次：白班"));
            assertTrue(text.contains("班长同意"));
            assertTrue(text.contains("主任同意"));
            assertTrue(text.contains("日期：2026年12月03日"));
            assertFalse(text.contains("日期：2026年12月03日 09:00"));
            assertEquals(0, document.getAllPictures().size());
        }
    }

    private AttendanceLeaveApprove approval(String role, Long userId, String opinion) {
        AttendanceLeaveApprove approval = new AttendanceLeaveApprove();
        approval.setApproveRole(role);
        approval.setApproveUser(userId);
        approval.setApproveOpinion(opinion);
        approval.setApproveStatus("APPROVED");
        approval.setApproveTime(LocalDateTime.of(2026, 12, 3, 9, 0));
        return approval;
    }
}
