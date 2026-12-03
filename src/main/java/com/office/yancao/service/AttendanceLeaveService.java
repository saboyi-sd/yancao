package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.AttendanceLeaveQueryDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.mapper.AttendanceLeaveApplyMapper;
import com.office.yancao.mapper.AttendanceLeaveApproveMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 请假审批服务类
 */
@Service
public class AttendanceLeaveService {

    @Autowired
    private AttendanceLeaveApplyMapper applyMapper;

    @Autowired
    private AttendanceLeaveApproveMapper approveMapper;

    /**
     * 提交请假申请
     */
    @Transactional
    public void submitApply(AttendanceLeaveApply apply) {
        // 设置申请状态为APPLYING
        apply.setStatus("APPLYING");
        apply.setCreateTime(LocalDateTime.now());
        applyMapper.insert(apply);
        
        // 生成两级审批记录（按顺序）
        createApprovalFlow(apply.getId());
    }

    /**
     * 创建审批流程
     */
    private void createApprovalFlow(Long applyId) {
        // 班长审批（第一级）
        AttendanceLeaveApprove groupApprove = new AttendanceLeaveApprove();
        groupApprove.setApplyId(applyId);
        groupApprove.setApproveRole("GROUP");
        groupApprove.setApproveStatus("PENDING");
        approveMapper.insert(groupApprove);
        
        // 车间主任审批（第二级）- 初始状态为PENDING
        AttendanceLeaveApprove deptApprove = new AttendanceLeaveApprove();
        deptApprove.setApplyId(applyId);
        deptApprove.setApproveRole("DEPT");
        deptApprove.setApproveStatus("PENDING");
        approveMapper.insert(deptApprove);
    }

    /**
     * 班长审批
     */
    @Transactional
    public void groupApprove(Long applyId, Long approverId, String opinion, String approved) {
        // 1. 获取班长审批记录
        AttendanceLeaveApprove groupApprove = approveMapper.findByApplyIdAndRole(applyId, "GROUP");

        System.out.println(approved);
        // 2. 更新审批记录
        groupApprove.setApproveUser(approverId);
        groupApprove.setApproveOpinion(opinion);
        groupApprove.setApproveStatus(approved);
        groupApprove.setApproveTime(LocalDateTime.now());
        approveMapper.update(groupApprove);
        
        // 3. 更新申请状态
        AttendanceLeaveApply apply = applyMapper.selectById(applyId);
        if (approved.equals("APPROVED")) {
            apply.setStatus("APPLYING"); // 等待车间主任审批
        } else {
            apply.setStatus("REJECTED"); // 班长驳回，流程结束
        }
        applyMapper.update(apply);
    }

    /**
     * 车间主任审批
     */
    @Transactional
    public void deptApprove(Long applyId, Long approverId, String opinion, String approved) {
        // 1. 检查班长是否已审批通过
        AttendanceLeaveApprove groupApprove = approveMapper.findByApplyIdAndRole(applyId, "GROUP");
        if (!"APPROVED".equals(groupApprove.getApproveStatus())) {
            throw new RuntimeException("班长尚未审批通过");
        }
        
        // 2. 获取车间主任审批记录
        AttendanceLeaveApprove deptApprove = approveMapper.findByApplyIdAndRole(applyId, "DEPT");
        
        // 3. 更新审批记录
        deptApprove.setApproveUser(approverId);
        deptApprove.setApproveOpinion(opinion);
        deptApprove.setApproveStatus(approved);
        deptApprove.setApproveTime(LocalDateTime.now());
        approveMapper.update(deptApprove);
        
        // 4. 更新申请最终状态
        AttendanceLeaveApply apply = applyMapper.selectById(applyId);
        apply.setStatus(approved);
        applyMapper.update(apply);
    }

    /**
     * 重新提交申请
     */
    @Transactional
    public void resubmitApply(AttendanceLeaveApply apply) {
        // 1. 检查原申请状态是否为REJECTED
        AttendanceLeaveApply original = applyMapper.selectById(apply.getId());
        if (!"REJECTED".equals(original.getStatus())) {
            throw new RuntimeException("只有被驳回的申请才能重新提交");
        }
        
        // 2. 更新申请信息
        apply.setStatus("APPLYING");
        applyMapper.update(apply);
        
        // 3. 删除旧的审批记录，重新生成审批流程
        approveMapper.deleteByApplyId(apply.getId());
        createApprovalFlow(apply.getId());
    }

    /**
     * 根据用户ID查询请假申请
     */
    public List<AttendanceLeaveApply> getApplyByUserId(Long userId) {
        return applyMapper.selectByUserId(userId);
    }

    /**
     * 根据ID查询申请详情
     */
    public AttendanceLeaveApply getApplyDetail(Long applyId) {
        return applyMapper.selectById(applyId);
    }

    /**
     * 查询申请的所有审批记录
     */
    public List<AttendanceLeaveApprove> getApprovalsByApplyId(Long applyId) {
        return approveMapper.findByApplyId(applyId);
    }

    /**
     * 根据班组查询待审批的申请（班长审批）
     */
    public List<AttendanceLeaveApply> getPendingGroupApprovals(String status, String groupName) {
        return applyMapper.selectPendingApprovalsByGroup(groupName, status, "group");
    }

    /**
     * 查询所有待审批的申请（车间主任审批）
     */
    public List<AttendanceLeaveApply> getPendingDeptApprovals(String status) {
        return applyMapper.selectByStatus(status, "DEPT");
    }

    /**
     * 取消请假申请
     */
    @Transactional
    public void cancelApply(Long applyId) {
        AttendanceLeaveApply apply = applyMapper.selectById(applyId);
        apply.setStatus("CANCELLED");
        applyMapper.update(apply);
    }

    /**
     * 分页查询请假申请列表（PC端使用）
     */
    public PageInfo<AttendanceLeaveApply> getLeaveList(AttendanceLeaveQueryDTO queryDTO) {
        // 设置分页参数
        PageHelper.startPage(queryDTO.getPageNum(), queryDTO.getPageSize());
        
        // 执行查询（PageHelper会自动处理分页）
        List<AttendanceLeaveApply> leaveList = applyMapper.selectLeaveList(
                queryDTO.getStatus(),
                queryDTO.getLeaveType(),
                queryDTO.getUsername(),
                queryDTO.getRole(),
                queryDTO.getGroupName(),
                queryDTO.getApproveStatus(),
                queryDTO.getApproveRole()
        );
        
        // 返回PageInfo对象（PageHelper会自动填充分页信息）
        return new PageInfo<>(leaveList);
    }
}