package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.AttendanceLeaveApplyDTO;
import com.office.yancao.dto.AttendanceLeaveApproveDTO;
import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.AttendanceLeaveQueryDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.service.AttendanceLeaveService;
import com.office.yancao.service.AttendanceLeaveWordService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/leave")
@RequiredArgsConstructor
@Validated
public class AttendanceLeaveController {

    private final AttendanceLeaveService attendanceLeaveService;
    private final AttendanceLeaveWordService attendanceLeaveWordService;

    @PostMapping("/apply")
    public Result<Long> submitApply(@Valid @RequestBody AttendanceLeaveApplyDTO dto) {
        return Result.success(attendanceLeaveService.submitApply(dto));
    }

    @GetMapping("/my-applications")
    public Result<List<AttendanceLeaveApply>> myApplications() {
        return Result.success(attendanceLeaveService.getMyApplications());
    }

    @GetMapping("/detail")
    public Result<AttendanceLeaveDetailDTO> detail(@RequestParam Long id) {
        return Result.success(attendanceLeaveService.getApplyDetail(id));
    }

    @GetMapping("/pending-group")
    public Result<List<AttendanceLeaveApply>> pendingGroup(@RequestParam String status) {
        return Result.success(attendanceLeaveService.getPendingGroupApprovals(status));
    }

    @GetMapping("/pending-dept")
    public Result<List<AttendanceLeaveApply>> pendingDept(@RequestParam String status) {
        return Result.success(attendanceLeaveService.getPendingDeptApprovals(status));
    }

    @PostMapping("/{id}/group-approve")
    public Result<Void> groupApprove(@PathVariable Long id,
                                     @Valid @RequestBody AttendanceLeaveApproveDTO dto) {
        attendanceLeaveService.groupApprove(id, dto);
        return Result.success();
    }

    @PostMapping("/{id}/dept-approve")
    public Result<Void> deptApprove(@PathVariable Long id,
                                    @Valid @RequestBody AttendanceLeaveApproveDTO dto) {
        attendanceLeaveService.deptApprove(id, dto);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        attendanceLeaveService.cancelApply(id);
        return Result.success();
    }

    @GetMapping("/list")
    public Result<PageInfo<AttendanceLeaveApply>> list(AttendanceLeaveQueryDTO queryDTO) {
        return Result.success(attendanceLeaveService.getLeaveList(queryDTO));
    }

    @GetMapping("/{id}/export-word")
    public void exportWord(@PathVariable Long id, HttpServletResponse response) throws IOException {
        AttendanceLeaveDetailDTO detail = attendanceLeaveService.getApplyDetail(id);
        byte[] content = attendanceLeaveWordService.generate(detail);
        String fileName = "员工请假单_" + detail.getApply().getUserName() + "_"
                + detail.getApply().getStartTime().toLocalDate() + ".docx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name())
                .replace("+", "%20");
        response.setContentType(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encoded);
        response.setContentLength(content.length);
        response.getOutputStream().write(content);
        response.getOutputStream().flush();
    }
}
