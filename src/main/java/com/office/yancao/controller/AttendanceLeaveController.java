package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.AttendanceLeaveQueryDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.service.AttendanceLeaveService;
import com.office.yancao.untils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 请假审批控制器
 */
@RestController
@RequestMapping("/api/leave")
public class AttendanceLeaveController {

    @Autowired
    private AttendanceLeaveService attendanceLeaveService;

    /**
     * 提交请假申请
     */
    @PostMapping("/apply")
    public Result<String> submitApply(@RequestBody AttendanceLeaveApply apply) {
        try {
            attendanceLeaveService.submitApply(apply);
            return Result.success("请假申请提交成功");
        } catch (Exception e) {
            return Result.fail("提交失败：" + e.getMessage());
        }
    }

    /**
     * 班长审批
     */
    @PostMapping("/group-approve")
    public Result<String> groupApprove(@RequestBody AttendanceLeaveApprove attendanceLeaveApprove) {
        try {
            attendanceLeaveService.groupApprove(attendanceLeaveApprove.getApplyId(), attendanceLeaveApprove.getApproveUser(),
                    attendanceLeaveApprove.getApproveOpinion(), attendanceLeaveApprove.getApproveStatus());
            return Result.success("审批通过"    );
        } catch (Exception e) {
            return Result.fail("审批失败：" + e.getMessage());
        }
    }

    /**
     * 车间主任审批
     */
    @PostMapping("/dept-approve")
    public Result<String> deptApprove(@RequestBody AttendanceLeaveApprove attendanceLeaveApprove) {
        try {
            attendanceLeaveService.deptApprove(attendanceLeaveApprove.getApplyId(), attendanceLeaveApprove.getApproveUser(),
                    attendanceLeaveApprove.getApproveOpinion(), attendanceLeaveApprove.getApproveStatus());
            return Result.success("审批通过");
        } catch (Exception e) {
            return Result.fail("审批失败：" + e.getMessage());
        }
    }

    /**
     * 重新提交申请
     */
    @PostMapping("/resubmit")
    public Result<String> resubmitApply(@RequestBody AttendanceLeaveApply apply) {
        try {
            attendanceLeaveService.resubmitApply(apply);
            return Result.success("重新提交成功");
        } catch (Exception e) {
            return Result.fail("重新提交失败：" + e.getMessage());
        }
    }

    /**
     * 根据用户ID查询请假申请
     */
    @GetMapping("/my-applications")
    public Result<List<AttendanceLeaveApply>> getMyApplications(@RequestParam Long userId) {
        try {
            List<AttendanceLeaveApply> applications = attendanceLeaveService.getApplyByUserId(userId);
            return Result.success(applications);
        } catch (Exception e) {
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 查询申请详情
     */
    @GetMapping("/detail")
    public Result<AttendanceLeaveDetailDTO> getApplyDetail(@RequestParam String id) {
        try {
            AttendanceLeaveApply apply = attendanceLeaveService.getApplyDetail(Long.valueOf(id));
            List<AttendanceLeaveApprove> approvals = attendanceLeaveService.getApprovalsByApplyId(Long.valueOf(id));
            
            AttendanceLeaveDetailDTO detail = new AttendanceLeaveDetailDTO();
            detail.setApply(apply);
            detail.setApprovals(approvals);
            
            return Result.success(detail);
        } catch (Exception e) {
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 班长查询待审批/已经审批/已拒绝的申请
     */
    @GetMapping("/pending-group-approvals")
    public Result<List<AttendanceLeaveApply>> getPendingGroupApprovals(@RequestParam("status") String status,
                                                                       @RequestParam("groupName") String groupName) {
        try {
            List<AttendanceLeaveApply> approvals = attendanceLeaveService.getPendingGroupApprovals(status, groupName);
            return Result.success(approvals);
        } catch (Exception e) {
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 车间主任查询待审批/已经审批/已拒绝的申请
     */
    @GetMapping("/pending-dept-approvals")
    public Result<List<AttendanceLeaveApply>> getPendingDeptApprovals(@RequestParam("status") String status) {
        try {
            List<AttendanceLeaveApply> approvals = attendanceLeaveService.getPendingDeptApprovals(status);
            return Result.success(approvals);
        } catch (Exception e) {
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 取消请假申请
     */
    @PostMapping("/cancel")
    public Result<String> cancelApply(@RequestParam Long applyId) {
        try {
            attendanceLeaveService.cancelApply(applyId);
            return Result.success("申请已取消");
        } catch (Exception e) {
            return Result.fail("取消失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询请假申请列表（PC端使用）
     */
    @GetMapping("/list")
    public Result<PageInfo<AttendanceLeaveApply>> getLeaveList(AttendanceLeaveQueryDTO queryDTO) {
        try {
            PageInfo<AttendanceLeaveApply> pageInfo = attendanceLeaveService.getLeaveList(queryDTO);
            return Result.success(pageInfo);
        } catch (Exception e) {
            return Result.fail("查询失败：" + e.getMessage());
        }
    }
}