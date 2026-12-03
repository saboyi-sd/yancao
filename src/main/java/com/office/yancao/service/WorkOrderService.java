package com.office.yancao.service;

import com.office.yancao.dto.ShiftContextDTO;
import com.office.yancao.dto.UserPostAssignmentDTO;
import com.office.yancao.dto.WorkDTO;
import com.office.yancao.dto.WorkOrderDetailDTO;
import com.office.yancao.entity.ShiftHandover;
import com.office.yancao.entity.User;
import com.office.yancao.entity.UserScopeRole;
import com.office.yancao.entity.VerificationSegment;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserScopeRoleMapper;
import com.office.yancao.mapper.VerificationSegmentMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.untils.BatchNoUtils;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private static final String STATUS_IN_VERIFICATION = "IN_VERIFICATION";

    private final WorkOrderMapper workOrderMapper;
    private final VerificationSegmentMapper verificationSegmentMapper;
    private final UserScopeRoleMapper userScopeRoleMapper;
    private final UserMapper userMapper;
    private final ShiftCalendarService shiftCalendarService;
    private final TobaccoGradeService tobaccoGradeService;

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderDetailDTO create(WorkDTO workDTO) {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO shift = shiftCalendarService.currentShift();
        User currentUser = userMapper.getUsersById(userId);
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        if ((currentUser == null || !"ADMIN".equalsIgnoreCase(currentUser.getRole()))
                && !Objects.equals(userTeam, shift.getTeamCode())) {
            throw new BusinessException(403, "当前用户不属于正在上班的班组，不能创建工单");
        }
        validateCreate(workDTO);
        validateBrandLine(workDTO);
        BatchNoUtils.parse(workDTO.getBatchNo());

        WorkOrder existing = workOrderMapper.selectByBatchNo(workDTO.getBatchNo().trim());
        if (existing != null) {
            throw new BusinessException(409, "批次号已存在，请勿重复创建工单");
        }

        WorkOrder order = new WorkOrder();
        order.setBatchNo(workDTO.getBatchNo().trim());
        order.setBrand(workDTO.getBrand().trim());
        order.setLineCode(workDTO.getLine().trim());
        order.setProductionDate(shift.getShiftDate());
        order.setShiftType(shift.getShiftType());
        order.setTeamCode(shift.getTeamCode());
        order.setClassId(shift.getTeamOrgId());
        order.setCreatedBy(userId);
        order.setStatus(STATUS_IN_VERIFICATION);
        order.setYield(workDTO.getYield());
        order.setNumber(workDTO.getNumber());
        order.setRemark(workDTO.getRemark());
        order.setImages(workDTO.getImages() == null ? null : String.join(",", workDTO.getImages()));
        order.setVersion(1);
        try {
            workOrderMapper.insertWorkOrder(order);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "批次号已存在，请勿重复创建工单");
        }

        for (VerificationSegment segment : verificationSegmentMapper.selectAllActive()) {
            workOrderMapper.insertTask(buildTask(order, segment));
        }
        return getDetail(order.getId());
    }

    public List<WorkOrderDetailDTO> listCurrentWorkOrders() {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO shift = shiftCalendarService.currentShift();
        User user = userMapper.getUsersById(userId);
        List<UserScopeRole> roles = userScopeRoleMapper.selectActiveByUser(userId, LocalDate.now());

        List<WorkOrder> orders;
        if (user != null && "ADMIN".equalsIgnoreCase(user.getRole())) {
            orders = workOrderMapper.selectAllActive(shift.getShiftDate());
        } else if (isTeamLeader(userId)) {
            orders = workOrderMapper.selectOrdersForTeam(
                    shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
        } else if (hasRole(roles, "WORKSHOP_VERIFIER")) {
            orders = workOrderMapper.selectActiveForWorkshop(shift.getShiftDate());
        } else {
            List<Long> sectionIds = sectionIds(roles);
            if (!sectionIds.isEmpty()) {
                orders = workOrderMapper.selectOrdersForSections(sectionIds, shift.getShiftDate());
            } else {
                orders = workOrderMapper.selectOrdersForTeam(
                        shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
            }
        }

        List<WorkOrderDetailDTO> result = new ArrayList<>();
        for (WorkOrder order : orders) {
            if (canView(order, user, roles, shift)) {
                result.add(buildDetail(order, user, roles, shift));
            }
        }
        return result;
    }

    public WorkOrderDetailDTO getDetail(Long orderId) {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO shift = shiftCalendarService.currentShift();
        User user = userMapper.getUsersById(userId);
        List<UserScopeRole> roles = userScopeRoleMapper.selectActiveByUser(userId, LocalDate.now());
        WorkOrder order = workOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if (!canView(order, user, roles, shift)) {
            throw new BusinessException(403, "无权查看该工单");
        }
        return buildDetail(order, user, roles, shift);
    }

    public WorkOrderDetailDTO getDetailByBatch(String batchNo) {
        WorkOrder order = workOrderMapper.selectByBatchNo(batchNo);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        return getDetail(order.getId());
    }

    public WorkOrder requireOrderByBatch(String batchNo) {
        WorkOrder order = workOrderMapper.selectByBatchNo(batchNo);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderTask ensureTask(Long workOrderId, VerificationSegment segment) {
        WorkOrderTask task = workOrderMapper.selectTaskByOrderAndSegmentForUpdate(workOrderId, segment.getSegmentCode());
        if (task != null) {
            return task;
        }
        WorkOrder order = workOrderMapper.selectById(workOrderId);
        WorkOrderTask created = buildTask(order, segment);
        workOrderMapper.insertTask(created);
        return created;
    }

    public boolean canOperateTask(WorkOrderTask task, ShiftContextDTO shift, Long userId) {
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        return userTeam != null
                && Objects.equals(userTeam, task.getAssignedTeamCode())
                && Objects.equals(shift.getShiftDate(), task.getAssignedShiftDate())
                && Objects.equals(shift.getShiftType(), task.getAssignedShiftType());
    }

    private WorkOrderDetailDTO buildDetail(WorkOrder order, User user, List<UserScopeRole> roles,
                                           ShiftContextDTO shift) {
        WorkOrderDetailDTO detail = new WorkOrderDetailDTO();
        detail.setOrder(order);

        List<WorkOrderTask> tasks;
        ShiftHandover pending = workOrderMapper.selectPendingHandoverByOrder(order.getId());
        boolean teamLeader = isTeamLeader(CurrentUserContext.requireUserId());
        String userTeam = workOrderMapper.selectTeamCodeByUserId(CurrentUserContext.requireUserId());
        boolean incomingPending = pending != null
                && Objects.equals(pending.getToTeamCode(), shift.getTeamCode())
                && Objects.equals(pending.getToShiftDate(), shift.getShiftDate())
                && Objects.equals(pending.getToShiftType(), shift.getShiftType());
        if (isAdmin(user) || hasRole(roles, "WORKSHOP_VERIFIER") || incomingPending) {
            tasks = workOrderMapper.selectTasksByOrder(order.getId());
        } else if (teamLeader) {
            tasks = workOrderMapper.selectTasksByOrderAndTeam(
                    order.getId(), shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
        } else if (hasRole(roles, "FOLLOWER_VERIFIER")) {
            tasks = workOrderMapper.selectTasksByOrderAndTeam(
                    order.getId(), shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
        } else {
            List<Long> sectionIds = sectionIds(roles);
            if (!sectionIds.isEmpty()) {
                tasks = workOrderMapper.selectTasksByOrderAndSections(order.getId(), sectionIds);
            } else {
                tasks = workOrderMapper.selectTasksByOrderAndTeam(
                        order.getId(), shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
                tasks = filterTasksByUserPost(
                        tasks, CurrentUserContext.requireUserId(), order.getLineCode());
            }
        }
        detail.setTasks(tasks);

        detail.setPendingHandover(pending);
        detail.setCurrentTeamCode(shift.getTeamCode());
        detail.setCurrentShiftType(shift.getShiftType());
        detail.setCanInitiateHandover(
                pending == null
                        && userTeam != null
                        && Objects.equals(userTeam, order.getTeamCode())
                        && Objects.equals(shift.getTeamCode(), order.getTeamCode())
                        && Objects.equals(shift.getShiftType(), order.getShiftType())
                        && Objects.equals(shift.getShiftDate(), order.getProductionDate())
        );
        detail.setCanConfirmHandover(
                pending != null
                        && Objects.equals(pending.getToTeamCode(), shift.getTeamCode())
                        && Objects.equals(pending.getToShiftDate(), shift.getShiftDate())
                        && Objects.equals(pending.getToShiftType(), shift.getShiftType())
                        && Objects.equals(userTeam, shift.getTeamCode())
        );
        detail.setReadOnly(pending != null && !detail.isCanConfirmHandover());
        return detail;
    }

    private boolean canView(WorkOrder order, User user, List<UserScopeRole> roles, ShiftContextDTO shift) {
        if (isAdmin(user) || hasRole(roles, "WORKSHOP_VERIFIER")) {
            return true;
        }
        List<Long> sectionIds = sectionIds(roles);
        if (!sectionIds.isEmpty()) {
            for (WorkOrderTask task : workOrderMapper.selectTasksByOrder(order.getId())) {
                if (sectionIds.contains(task.getSectionTypeId())) {
                    return true;
                }
            }
            return false;
        }
        ShiftHandover pending = workOrderMapper.selectPendingHandoverForIncoming(
                order.getId(), shift.getTeamCode(), shift.getShiftDate(), shift.getShiftType());
        if (pending != null) {
            return true;
        }
        boolean teamMatches = Objects.equals(order.getTeamCode(), shift.getTeamCode())
                && Objects.equals(order.getShiftType(), shift.getShiftType())
                && Objects.equals(order.getProductionDate(), shift.getShiftDate());
        if (!teamMatches) {
            return false;
        }
        Long userId = CurrentUserContext.requireUserId();
        if (isTeamLeader(userId) || hasRole(roles, "FOLLOWER_VERIFIER")) {
            return true;
        }
        // 查看范围按班组/班次放开，A 线人员可以查看同班组的 B 线工单；
        // 具体岗位和线别的可操作范围仍由 buildDetail 和提交接口控制。
        List<UserPostAssignmentDTO> assignments =
                workOrderMapper.selectUserPostAssignments(userId);
        return assignments != null && !assignments.isEmpty();
    }

    private WorkOrderTask buildTask(WorkOrder order, VerificationSegment segment) {
        WorkOrderTask task = new WorkOrderTask();
        task.setWorkOrderId(order.getId());
        task.setSegmentCode(segment.getSegmentCode());
        task.setSegmentName(segment.getSegmentName());
        task.setSectionTypeId(segment.getSectionTypeId());
        task.setPagePath(segment.getPagePath());
        task.setRequiredCount(segment.getRequiredCount());
        task.setDataCount(0);
        task.setAssignedTeamCode(order.getTeamCode());
        task.setAssignedShiftDate(order.getProductionDate());
        task.setAssignedShiftType(order.getShiftType());
        task.setStatus("PENDING");
        task.setCurrentStep("PENDING");
        task.setVersion(1);
        return task;
    }

    private void validateCreate(WorkDTO dto) {
        if (dto == null) {
            throw new BusinessException(400, "工单参数不能为空");
        }
        if (isBlank(dto.getLine())) {
            throw new BusinessException(400, "产线不能为空");
        }
        if (isBlank(dto.getBrand())) {
            throw new BusinessException(400, "牌号不能为空");
        }
        if (isBlank(dto.getBatchNo())) {
            throw new BusinessException(400, "批次号不能为空");
        }
        if (isBlank(dto.getNumber())) {
            throw new BusinessException(400, "工单编号不能为空");
        }
        if (isBlank(dto.getYield())) {
            throw new BusinessException(400, "产量不能为空");
        }
    }

    private void validateBrandLine(WorkDTO dto) {
        String lineCode;
        if ("叶A".equals(dto.getLine())) {
            lineCode = "LEAF_A";
        } else if ("叶B".equals(dto.getLine())) {
            lineCode = "LEAF_B";
        } else if ("丝A".equals(dto.getLine())) {
            lineCode = "SILK_A";
        } else if ("丝B/C".equals(dto.getLine())) {
            lineCode = "SILK_B_C";
        } else {
            throw new BusinessException(400, "产线不正确");
        }
        if (!tobaccoGradeService.isGradeAllowed(dto.getBrand(), lineCode)) {
            throw new BusinessException(400, "当前牌号不允许在该产线使用");
        }
    }

    private boolean isAdmin(User user) {
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }

    private boolean isTeamLeader(Long userId) {
        String roleCode = workOrderMapper.selectTeamRoleCodeByUserId(userId);
        return "TEAM_LEADER".equals(roleCode) || "DEPUTY_TEAM_LEADER".equals(roleCode);
    }

    private boolean hasRole(List<UserScopeRole> roles, String roleCode) {
        for (UserScopeRole role : roles) {
            if (roleCode.equals(role.getRoleCode()) && Integer.valueOf(1).equals(role.getIsActive())) {
                return true;
            }
        }
        return false;
    }

    private List<Long> sectionIds(List<UserScopeRole> roles) {
        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> result = new ArrayList<>();
        for (UserScopeRole role : roles) {
            if ("SECTION_LEADER".equals(role.getRoleCode())
                    && "SECTION".equals(role.getScopeType())
                    && Integer.valueOf(1).equals(role.getIsActive())) {
                result.add(role.getScopeId());
            }
        }
        return result;
    }

    public boolean userCanOperateSegment(Long userId, String orderLine, String segmentName) {
        return !filterTasksByUserPost(
                Collections.singletonList(createSegmentProbe(segmentName)),
                userId,
                orderLine
        ).isEmpty();
    }

    private List<WorkOrderTask> filterTasksByUserPost(
            List<WorkOrderTask> tasks, Long userId, String orderLine) {
        List<UserPostAssignmentDTO> assignments = workOrderMapper.selectUserPostAssignments(userId);
        if (assignments == null || assignments.isEmpty()) {
            return Collections.emptyList();
        }
        List<WorkOrderTask> result = new ArrayList<>();
        for (WorkOrderTask task : tasks) {
            for (UserPostAssignmentDTO assignment : assignments) {
                if (matchesPost(assignment.getPostName(), task.getSegmentName())
                        && matchesLine(assignment.getLineCode(), orderLine)) {
                    result.add(task);
                    break;
                }
            }
        }
        return result;
    }

    private WorkOrderTask createSegmentProbe(String segmentName) {
        WorkOrderTask task = new WorkOrderTask();
        task.setSegmentName(segmentName);
        return task;
    }

    private boolean matchesLine(String assignmentLine, String orderLine) {
        if (isBlank(assignmentLine)) {
            return true;
        }
        return assignmentLine.trim().equalsIgnoreCase(extractLineSuffix(orderLine));
    }

    private String extractLineSuffix(String orderLine) {
        if (orderLine == null) {
            return "";
        }
        String value = orderLine.trim();
        if (value.endsWith("B/C")) {
            return "B/C";
        }
        if (!value.isEmpty()) {
            char last = value.charAt(value.length() - 1);
            if (last == 'A' || last == 'B' || last == 'C') {
                return String.valueOf(last);
            }
        }
        return value.toUpperCase();
    }

    private boolean matchesPost(String postName, String segmentName) {
        if (postName == null || segmentName == null) {
            return false;
        }
        String normalizedPost = postName.trim()
                .replaceAll("(?i)(?:B/C|[ABC])$", "")
                .replace("片烟入库", "片烟出库")
                .replace("丝库工/跟班验证员", "丝库");
        return normalizedPost.equals(segmentName);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
