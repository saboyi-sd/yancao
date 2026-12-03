package com.office.yancao.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.office.yancao.dto.ShiftContextDTO;
import com.office.yancao.dto.VerificationApproveDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.VerificationData;
import com.office.yancao.entity.VerificationSegment;
import com.office.yancao.entity.VerificationStepConfig;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserScopeRoleMapper;
import com.office.yancao.mapper.VerificationDataMapper;
import com.office.yancao.mapper.VerificationSegmentMapper;
import com.office.yancao.mapper.VerificationStepConfigMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class VerificationWorkflowService {

    private final WorkOrderMapper workOrderMapper;
    private final VerificationSegmentMapper verificationSegmentMapper;
    private final VerificationStepConfigMapper stepConfigMapper;
    private final UserScopeRoleMapper userScopeRoleMapper;
    private final VerificationDataMapper verificationDataMapper;
    private final WorkOrderService workOrderService;
    private final ShiftCalendarService shiftCalendarService;
    private final UserMapper userMapper;
    private final PasswordService passwordService;
    private final ObjectMapper objectMapper;

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderTask submitOperatorData(VerificationData data) {
        if (data == null || isBlank(data.getBatchId()) || isBlank(data.getSegment())) {
            throw new BusinessException(400, "批次号和岗位不能为空");
        }
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO shift = shiftCalendarService.currentShift();
        WorkOrder order = requireOrder(data.getBatchId());
        ensureNotIncomingBeforeHandover(order.getId(), userId);
        if (!isBlank(data.getBrand()) && !data.getBrand().equals(order.getBrand())) {
            throw new BusinessException(400, "提交品牌与工单品牌不一致");
        }
        VerificationSegment segment = verificationSegmentMapper.selectByName(data.getSegment());
        if (segment == null) {
            throw new BusinessException(400, "未配置该验证岗位");
        }
        WorkOrderTask task = workOrderService.ensureTask(order.getId(), segment);
        if ("COMPLETED".equals(task.getStatus())) {
            throw new BusinessException(409, "该岗位验证已完成，不能重复提交");
        }
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        if (userTeam == null) {
            throw new BusinessException(403, "当前账号未配置所属班组，不能提交操作工验证内容");
        }
        if (!Objects.equals(userTeam, task.getAssignedTeamCode())) {
            throw new BusinessException(
                    403,
                    "该岗位当前由" + teamLabel(task.getAssignedTeamCode())
                            + "负责，当前账号属于" + teamLabel(userTeam));
        }
        if (!Objects.equals(shift.getShiftDate(), task.getAssignedShiftDate())
                || !Objects.equals(shift.getShiftType(), task.getAssignedShiftType())) {
            throw new BusinessException(
                    409,
                    "该任务属于" + task.getAssignedShiftDate() + " "
                            + shiftLabel(task.getAssignedShiftType())
                            + "，当前是" + shift.getShiftDate() + " "
                            + shiftLabel(shift.getShiftType()));
        }
        if (!workOrderService.userCanOperateSegment(
                userId, order.getLineCode(), segment.getSegmentName())) {
            throw new BusinessException(403, "当前账号的主辅岗位或线别与工单不匹配");
        }
        int submittedCount = data.getDataCount() == null ? 0 : data.getDataCount();
        submittedCount = Math.max(0, Math.min(submittedCount, segment.getRequiredCount()));
        int updated = workOrderMapper.updateTaskOperator(
                task.getId(), userId, shift.getTeamCode(), shift.getShiftDate(),
                shift.getShiftType(), submittedCount,
                task.getVersion());
        if (updated == 0) {
            throw new BusinessException(409, "岗位验证状态已变化，请刷新后重试");
        }
        WorkOrderTask saved = workOrderMapper.selectTaskById(task.getId());
        String resultJson = toJson(data.getVerificationResult());
        workOrderMapper.insertVerificationRecord(
                order.getId(), task.getId(), "OPERATOR_SUBMIT", "OPERATOR_SUBMITTED",
                userId, userName(userId), shift.getTeamCode(), shift.getShiftDate(),
                shift.getShiftType(), resultJson, null);
        insertLegacy(data, saved, resultJson, userId);
        return saved;
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderTask approve(VerificationApproveDTO dto) {
        User approver = authenticate(dto.getAccount(), dto.getPassword());
        WorkOrder order = requireOrder(dto.getBatchId());
        VerificationSegment segment = verificationSegmentMapper.selectByName(dto.getSegment());
        if (segment == null) {
            throw new BusinessException(400, "未配置该验证岗位");
        }
        ensureNotIncomingBeforeHandover(order.getId(), approver.getId());
        WorkOrderTask task = workOrderService.ensureTask(order.getId(), segment);
        if (!Objects.equals(task.getVersion(), dto.getExpectedVersion())) {
            throw new BusinessException(409, "验证状态已变化，请刷新后重试");
        }
        VerificationStepConfig step = stepConfigMapper.selectByCode(dto.getStepCode());
        if (step == null) {
            throw new BusinessException(400, "无效的验证步骤");
        }
        validateStepPermission(approver, task, step);

        int updated;
        String nextStatus;
        String nextStep;
        if ("SECTION_LEADER".equals(step.getStepCode())) {
            updated = workOrderMapper.updateTaskSectionApproved(task.getId(), approver.getId(), task.getVersion());
            nextStatus = "SECTION_APPROVED";
            nextStep = "SECTION_LEADER";
        } else if ("FOLLOWER_VERIFIER".equals(step.getStepCode())) {
            updated = workOrderMapper.updateTaskFollowerVerified(task.getId(), approver.getId(), task.getVersion());
            nextStatus = "FOLLOWER_VERIFIED";
            nextStep = "FOLLOWER_VERIFIER";
        } else if ("WORKSHOP_VERIFIER".equals(step.getStepCode())) {
            updated = workOrderMapper.updateTaskWorkshopVerified(task.getId(), approver.getId(), task.getVersion());
            nextStatus = "COMPLETED";
            nextStep = "WORKSHOP_VERIFIER";
        } else {
            throw new BusinessException(400, "不支持的验证步骤");
        }
        if (updated == 0) {
            throw new BusinessException(409, "验证状态已变化或当前步骤尚未轮到该角色");
        }

        ShiftContextDTO shift = shiftCalendarService.currentShift();
        Map<String, Object> audit = new HashMap<>();
        audit.put("stepCode", step.getStepCode());
        audit.put("status", nextStatus);
        audit.put("approverId", approver.getId());
        audit.put("selfApproved", Objects.equals(task.getOperatorId(), approver.getId()));
        workOrderMapper.insertVerificationRecord(
                order.getId(), task.getId(), "APPROVE", nextStep, approver.getId(),
                approver.getUsername(), shift.getTeamCode(), shift.getShiftDate(),
                shift.getShiftType(), toJson(audit), dto.getRemark());

        mergeLegacyVerification(order, segment, task, step, approver, dto.getRemark(), shift);
        if ("COMPLETED".equals(nextStatus)
                && workOrderMapper.countIncompleteTasks(order.getId()) == 0) {
            workOrderMapper.markOrderCompleted(order.getId());
        }
        return workOrderMapper.selectTaskById(task.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderTask markException(VerificationApproveDTO dto) {
        User approver = authenticate(dto.getAccount(), dto.getPassword());
        WorkOrder order = requireOrder(dto.getBatchId());
        VerificationSegment segment = verificationSegmentMapper.selectByName(dto.getSegment());
        if (segment == null) {
            throw new BusinessException(400, "未配置该验证岗位");
        }
        ensureNotIncomingBeforeHandover(order.getId(), approver.getId());
        WorkOrderTask task = workOrderService.ensureTask(order.getId(), segment);
        if (!Objects.equals(task.getVersion(), dto.getExpectedVersion())) {
            throw new BusinessException(409, "验证状态已变化，请刷新后重试");
        }
        VerificationStepConfig step = stepConfigMapper.selectByCode(dto.getStepCode());
        if (step == null) {
            throw new BusinessException(400, "无效的验证步骤");
        }
        validateStepPermission(approver, task, step);
        int updated = workOrderMapper.updateTaskException(
                task.getId(), step.getStepCode(), task.getVersion());
        if (updated == 0) {
            throw new BusinessException(409, "验证状态已变化，请刷新后重试");
        }
        ShiftContextDTO shift = shiftCalendarService.currentShift();
        Map<String, Object> audit = new HashMap<>();
        audit.put("stepCode", step.getStepCode());
        audit.put("status", "EXCEPTION");
        audit.put("approverId", approver.getId());
        workOrderMapper.insertVerificationRecord(
                order.getId(), task.getId(), "EXCEPTION", step.getStepCode(),
                approver.getId(), approver.getUsername(), shift.getTeamCode(),
                shift.getShiftDate(), shift.getShiftType(), toJson(audit), dto.getRemark());
        mergeLegacyException(order, segment, task, step, approver, dto.getRemark(), shift);
        return workOrderMapper.selectTaskById(task.getId());
    }

    public List<WorkOrderTask> getTasksByBatch(String batchId) {
        WorkOrder order = requireOrder(batchId);
        return workOrderService.getDetail(order.getId()).getTasks();
    }

    private void validateStepPermission(User approver, WorkOrderTask task, VerificationStepConfig step) {
        LocalDate today = LocalDate.now();
        if (task.getDataCount() == null
                || task.getRequiredCount() == null
                || task.getDataCount() < task.getRequiredCount()) {
            throw new BusinessException(409, "该岗位内容点尚未上传完整，不能进入审批");
        }
        String scopeType = step.getScopeType();
        Long scopeId;
        if ("SECTION".equals(scopeType)) {
            scopeId = task.getSectionTypeId();
            if (userScopeRoleMapper.countActive(
                    approver.getId(), step.getRequiredRoleCode(), scopeType, scopeId, today) == 0) {
                throw new BusinessException(403, "仅本工段段长可以执行该验证");
            }
            if (!"OPERATOR_SUBMITTED".equals(task.getStatus())
                    && !"EXCEPTION".equals(task.getStatus())) {
                throw new BusinessException(409, "请先完成岗位数据提交");
            }
            return;
        }
        if ("TEAM".equals(scopeType)) {
            scopeId = workOrderMapper.selectTeamOrgIdByCode(task.getAssignedTeamCode());
            if (userScopeRoleMapper.countActive(
                    approver.getId(), step.getRequiredRoleCode(), scopeType, scopeId, today) == 0) {
                throw new BusinessException(403, "仅当前责任班组的跟班验证员可以执行该验证");
            }
            if (!"SECTION_APPROVED".equals(task.getStatus())
                    && !"EXCEPTION".equals(task.getStatus())) {
                throw new BusinessException(409, "请先完成段长验证");
            }
            return;
        }
        if ("WORKSHOP".equals(scopeType)) {
            if (userScopeRoleMapper.countActive(
                    approver.getId(), step.getRequiredRoleCode(), scopeType, 0L, today) == 0) {
                throw new BusinessException(403, "仅车间验证人员可以执行该验证");
            }
            if (!"FOLLOWER_VERIFIED".equals(task.getStatus())
                    && !"EXCEPTION".equals(task.getStatus())) {
                throw new BusinessException(409, "请先完成跟班验证");
            }
            return;
        }
        throw new BusinessException(400, "验证步骤范围配置错误");
    }

    private User authenticate(String account, String password) {
        User user = userMapper.getUserByAccount(account);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(401, "验证账号不存在或已停用");
        }
        if (!passwordService.matches(password, user.getPassword())) {
            throw new BusinessException(401, "验证账号或密码错误");
        }
        return user;
    }

    private void ensureNotIncomingBeforeHandover(Long workOrderId, Long approverId) {
        com.office.yancao.entity.ShiftHandover pending =
                workOrderMapper.selectPendingHandoverByOrder(workOrderId);
        if (pending == null) {
            return;
        }
        String userTeam = workOrderMapper.selectTeamCodeByUserId(approverId);
        ShiftContextDTO current = shiftCalendarService.currentShift();
        if (Objects.equals(userTeam, pending.getToTeamCode())
                && Objects.equals(current.getShiftDate(), pending.getToShiftDate())
                && Objects.equals(current.getShiftType(), pending.getToShiftType())) {
            throw new BusinessException(403, "请先确认上一班交班后再继续验证");
        }
    }

    private WorkOrder requireOrder(String batchNo) {
        WorkOrder order = workOrderMapper.selectByBatchNo(batchNo);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        return order;
    }

    private void insertLegacy(VerificationData data, WorkOrderTask task, String resultJson, Long userId) {
        workOrderMapper.insertLegacyVerificationData(
                data.getBatchId(), data.getBrand(), data.getSegment(), resultJson,
                task.getDataCount(),
                userId);
    }

    private void mergeLegacyVerification(WorkOrder order, VerificationSegment segment,
                                         WorkOrderTask task, VerificationStepConfig step,
                                         User approver, String remark, ShiftContextDTO shift) {
        Map<String, Object> result = existingResult(order.getBatchNo(), segment.getSegmentName());
        result.put("stepCode", step.getStepCode());
        result.put("current_step", step.getStepOrder() + 1);
        result.put("verified_time", java.time.LocalDateTime.now().toString());
        result.put("operatorId", approver.getId());
        if ("SECTION_LEADER".equals(step.getStepCode())) {
            result.put("status", "foreman_validated");
            result.put("foreman", approver.getUsername());
            result.put("section_leader_id", approver.getId());
            result.put("selfApproved", Objects.equals(task.getOperatorId(), approver.getId()));
        } else if ("FOLLOWER_VERIFIER".equals(step.getStepCode())) {
            result.put("status", "follower_validated");
            result.put("follower", approver.getUsername());
            result.put("follower_id", approver.getId());
        } else {
            result.put("status", "workshop_validated");
            result.put("workshop", approver.getUsername());
            result.put("workshop_verifier_id", approver.getId());
        }
        if (!isBlank(remark)) {
            result.put("remark", remark);
        }
        workOrderMapper.insertLegacyVerificationData(
                order.getBatchNo(), order.getBrand(), segment.getSegmentName(),
                toJson(result), task.getRequiredCount(), approver.getId());
    }

    private void mergeLegacyException(WorkOrder order, VerificationSegment segment,
                                      WorkOrderTask task, VerificationStepConfig step,
                                      User approver, String remark, ShiftContextDTO shift) {
        Map<String, Object> result = existingResult(order.getBatchNo(), segment.getSegmentName());
        result.put("status", "exception");
        result.put("exception_step", step.getStepCode());
        result.put("exception_by", approver.getUsername());
        result.put("exception_time", java.time.LocalDateTime.now().toString());
        if (!isBlank(remark)) {
            result.put("remark", remark);
        }
        workOrderMapper.insertLegacyVerificationData(
                order.getBatchNo(), order.getBrand(), segment.getSegmentName(),
                toJson(result), task.getRequiredCount(), approver.getId());
    }

    private Map<String, Object> existingResult(String batchNo, String segment) {
        VerificationData latest = verificationDataMapper.selectLatestByBatchIdAndSegment(batchNo, segment);
        if (latest == null || latest.getVerificationResult() == null) {
            return new HashMap<>();
        }
        return new HashMap<>(latest.getVerificationResult());
    }

    private String userName(Long userId) {
        User user = userMapper.getUsersById(userId);
        return user == null ? null : user.getUsername();
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? new HashMap<>() : value);
        } catch (JsonProcessingException e) {
            throw new BusinessException(400, "验证数据格式错误");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String teamLabel(String teamCode) {
        if ("JIA".equals(teamCode)) {
            return "甲班";
        }
        if ("YI".equals(teamCode)) {
            return "乙班";
        }
        return teamCode;
    }

    private String shiftLabel(String shiftType) {
        if ("DAY".equals(shiftType)) {
            return "白班";
        }
        if ("MID".equals(shiftType)) {
            return "中班";
        }
        return shiftType;
    }
}
