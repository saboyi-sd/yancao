package com.office.yancao.service.admin;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.WorkOrderDetailDTO;
import com.office.yancao.dto.admin.AdminWorkOrderQueryDTO;
import com.office.yancao.dto.admin.AdminWorkOrderSaveDTO;
import com.office.yancao.entity.ShiftDefinition;
import com.office.yancao.entity.User;
import com.office.yancao.entity.VerificationSegment;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.mapper.ShiftDefinitionMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.VerificationSegmentMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.service.TobaccoGradeService;
import com.office.yancao.untils.BatchNoUtils;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkOrderAdminService {

    private final WorkOrderMapper workOrderMapper;
    private final VerificationSegmentMapper verificationSegmentMapper;
    private final ShiftDefinitionMapper shiftDefinitionMapper;
    private final UserMapper userMapper;
    private final TobaccoGradeService tobaccoGradeService;

    public PageInfo<WorkOrder> page(AdminWorkOrderQueryDTO query) {
        requireAdmin();
        if (query == null) {
            query = new AdminWorkOrderQueryDTO();
        }
        int pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : query.getPageSize();
        PageHelper.startPage(pageNum, Math.min(pageSize, 100));
        return new PageInfo<>(workOrderMapper.selectAdminPage(query));
    }

    public WorkOrderDetailDTO detail(Long id) {
        requireAdmin();
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在或已删除");
        }
        WorkOrderDetailDTO detail = new WorkOrderDetailDTO();
        detail.setOrder(order);
        detail.setTasks(workOrderMapper.selectTasksByOrder(id));
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderDetailDTO create(AdminWorkOrderSaveDTO dto) {
        requireAdmin();
        validate(dto);
        BatchNoUtils.parse(dto.getBatchNo().trim());
        validateBrandLine(dto.getBrand().trim(), dto.getLineCode().trim());
        if (workOrderMapper.selectByBatchNo(dto.getBatchNo().trim()) != null) {
            throw new BusinessException(409, "批次号已存在，请勿重复创建工单");
        }

        WorkOrder order = toEntity(dto);
        order.setCreatedBy(CurrentUserContext.requireUserId());
        order.setStatus(normalizeStatus(dto.getStatus()));
        order.setClassId(workOrderMapper.selectTeamOrgIdByCode(order.getTeamCode()));
        order.setVersion(1);
        try {
            workOrderMapper.insertWorkOrder(order);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "批次号已存在，请勿重复创建工单");
        }
        createTasks(order);
        return detail(order.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderDetailDTO update(Long id, AdminWorkOrderSaveDTO dto) {
        requireAdmin();
        WorkOrder existing = workOrderMapper.selectByIdForUpdate(id);
        if (existing == null) {
            throw new BusinessException(404, "工单不存在或已删除");
        }
        validate(dto);
        BatchNoUtils.parse(dto.getBatchNo().trim());
        validateBrandLine(dto.getBrand().trim(), dto.getLineCode().trim());
        WorkOrder sameBatch = workOrderMapper.selectByBatchNo(dto.getBatchNo().trim());
        if (sameBatch != null && !sameBatch.getId().equals(id)) {
            throw new BusinessException(409, "批次号已被其他工单使用");
        }

        WorkOrder order = toEntity(dto);
        order.setId(id);
        order.setCreatedBy(existing.getCreatedBy());
        order.setStatus(normalizeStatus(dto.getStatus()));
        order.setClassId(workOrderMapper.selectTeamOrgIdByCode(order.getTeamCode()));
        int updated = workOrderMapper.updateAdminWorkOrder(order);
        if (updated == 0) {
            throw new BusinessException(409, "工单更新失败，请刷新后重试");
        }
        if (!existing.getTeamCode().equals(order.getTeamCode())
                || !existing.getProductionDate().equals(order.getProductionDate())
                || !existing.getShiftType().equals(order.getShiftType())) {
            workOrderMapper.updatePendingTaskAssignmentByAdmin(
                    id, order.getTeamCode(), order.getProductionDate(), order.getShiftType());
        }
        return detail(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireAdmin();
        if (workOrderMapper.softDelete(id, CurrentUserContext.requireUserId()) == 0) {
            throw new BusinessException(404, "工单不存在或已删除");
        }
    }

    private void createTasks(WorkOrder order) {
        for (VerificationSegment segment : verificationSegmentMapper.selectAllActive()) {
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
            workOrderMapper.insertTask(task);
        }
    }

    private WorkOrder toEntity(AdminWorkOrderSaveDTO dto) {
        WorkOrder order = new WorkOrder();
        order.setBatchNo(dto.getBatchNo().trim());
        order.setBrand(dto.getBrand().trim());
        order.setLineCode(dto.getLineCode().trim());
        order.setProductionDate(dto.getProductionDate());
        order.setShiftType(dto.getShiftType().trim().toUpperCase());
        order.setTeamCode(dto.getTeamCode().trim().toUpperCase());
        order.setNumber(dto.getNumber());
        order.setYield(dto.getYield());
        order.setRemark(dto.getRemark());
        order.setImages(dto.getImages());
        return order;
    }

    private void validate(AdminWorkOrderSaveDTO dto) {
        if (dto == null || isBlank(dto.getBatchNo()) || isBlank(dto.getBrand())
                || isBlank(dto.getLineCode()) || dto.getProductionDate() == null
                || isBlank(dto.getShiftType()) || isBlank(dto.getTeamCode())) {
            throw new BusinessException(400, "批次号、牌号、线组、生产日期、班次和班组不能为空");
        }
        if (!"JIA".equalsIgnoreCase(dto.getTeamCode()) && !"YI".equalsIgnoreCase(dto.getTeamCode())) {
            throw new BusinessException(400, "班组只能是 JIA 或 YI");
        }
        List<ShiftDefinition> shifts = shiftDefinitionMapper.selectAll();
        boolean shiftExists = false;
        for (ShiftDefinition shift : shifts) {
            if (shift.getShiftType().equalsIgnoreCase(dto.getShiftType())) {
                shiftExists = true;
                break;
            }
        }
        if (!shiftExists) {
            throw new BusinessException(400, "班次不存在");
        }
    }

    private void validateBrandLine(String brand, String lineCode) {
        String code;
        if ("叶A".equals(lineCode)) {
            code = "LEAF_A";
        } else if ("叶B".equals(lineCode)) {
            code = "LEAF_B";
        } else if ("丝A".equals(lineCode)) {
            code = "SILK_A";
        } else if ("丝B/C".equals(lineCode)) {
            code = "SILK_B_C";
        } else {
            throw new BusinessException(400, "线组不正确");
        }
        if (!tobaccoGradeService.isGradeAllowed(brand, code)) {
            throw new BusinessException(400, "当前牌号不允许在该产线使用");
        }
    }

    private String normalizeStatus(String status) {
        if (isBlank(status)) {
            return "IN_VERIFICATION";
        }
        if (!"IN_VERIFICATION".equals(status) && !"COMPLETED".equals(status) && !"ABNORMAL".equals(status)) {
            throw new BusinessException(400, "工单状态不正确");
        }
        return status;
    }

    private void requireAdmin() {
        User user = userMapper.getUsersById(CurrentUserContext.requireUserId());
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(403, "仅管理员可以维护工单");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
