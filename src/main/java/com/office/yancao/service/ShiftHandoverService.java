package com.office.yancao.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.office.yancao.dto.ShiftContextDTO;
import com.office.yancao.entity.ShiftHandover;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShiftHandoverService {

    private final WorkOrderMapper workOrderMapper;
    private final ShiftCalendarService shiftCalendarService;
    private final ObjectMapper objectMapper;

    @Transactional(rollbackFor = Exception.class)
    public ShiftHandover initiate(Long workOrderId, String remark) {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO current = shiftCalendarService.currentShift();
        WorkOrder order = workOrderMapper.selectByIdForUpdate(workOrderId);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        if (!Objects.equals(userTeam, order.getTeamCode())
                || !Objects.equals(current.getTeamCode(), order.getTeamCode())
                || !Objects.equals(current.getShiftType(), order.getShiftType())
                || !Objects.equals(current.getShiftDate(), order.getProductionDate())) {
            throw new BusinessException(403, "只有当前交班班组可以发起交班");
        }
        if (workOrderMapper.selectPendingHandoverByOrder(workOrderId) != null) {
            throw new BusinessException(409, "该工单已有待确认的交班单");
        }
        ShiftContextDTO next = shiftCalendarService.nextShift(current);
        List<WorkOrderTask> pendingTasks = workOrderMapper.selectPendingTasksForHandover(workOrderId);

        ShiftHandover handover = new ShiftHandover();
        handover.setWorkOrderId(workOrderId);
        handover.setFromTeamCode(order.getTeamCode());
        handover.setToTeamCode(next.getTeamCode());
        handover.setFromShiftDate(current.getShiftDate());
        handover.setFromShiftType(current.getShiftType());
        handover.setToShiftDate(next.getShiftDate());
        handover.setToShiftType(next.getShiftType());
        handover.setStatus("WAITING_INCOMING_CONFIRM");
        handover.setSnapshotJson(toJson(pendingTasks));
        handover.setInitiatedBy(userId);
        handover.setRemark(remark);
        workOrderMapper.insertHandover(handover);
        return workOrderMapper.selectPendingHandoverByOrder(workOrderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrder confirm(Long workOrderId, Long handoverId, String remark) {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO current = shiftCalendarService.currentShift();
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        ShiftHandover handover = workOrderMapper.selectPendingHandoverForIncoming(
                workOrderId, current.getTeamCode(), current.getShiftDate(), current.getShiftType());
        if (handover == null || !Objects.equals(handover.getId(), handoverId)) {
            throw new BusinessException(404, "未找到当前班次待确认的交班单");
        }
        if (!Objects.equals(userTeam, handover.getToTeamCode())) {
            throw new BusinessException(403, "只有接班班组人员可以确认交班");
        }
        int updated = workOrderMapper.confirmHandover(handoverId, userId, remark);
        if (updated == 0) {
            throw new BusinessException(409, "交班单状态已变化");
        }
        workOrderMapper.transferPendingTasks(
                workOrderId, handover.getToTeamCode(),
                handover.getToShiftDate(), handover.getToShiftType());
        workOrderMapper.updateOrderAssignment(
                workOrderId, handover.getToTeamCode(),
                handover.getToShiftDate(), handover.getToShiftType());
        return workOrderMapper.selectById(workOrderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ShiftHandover reject(Long workOrderId, Long handoverId, String remark) {
        Long userId = CurrentUserContext.requireUserId();
        ShiftContextDTO current = shiftCalendarService.currentShift();
        String userTeam = workOrderMapper.selectTeamCodeByUserId(userId);
        ShiftHandover handover = workOrderMapper.selectPendingHandoverForIncoming(
                workOrderId, current.getTeamCode(), current.getShiftDate(), current.getShiftType());
        if (handover == null || !Objects.equals(handover.getId(), handoverId)) {
            throw new BusinessException(404, "未找到当前班次待确认的交班单");
        }
        if (!Objects.equals(userTeam, handover.getToTeamCode())) {
            throw new BusinessException(403, "只有接班班组人员可以退回交班");
        }
        int updated = workOrderMapper.rejectHandover(handoverId, userId, remark);
        if (updated == 0) {
            throw new BusinessException(409, "交班单状态已变化");
        }
        return workOrderMapper.selectPendingHandoverByOrder(workOrderId);
    }

    public List<ShiftHandover> history(Long workOrderId) {
        return workOrderMapper.selectHandoversByOrder(workOrderId);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException(500, "交班快照生成失败");
        }
    }
}
