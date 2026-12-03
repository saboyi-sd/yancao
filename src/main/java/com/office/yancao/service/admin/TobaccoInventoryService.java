package com.office.yancao.service.admin;

import com.office.yancao.dto.OrgOptionDTO;
import com.office.yancao.dto.TobaccoInventorySaveDTO;
import com.office.yancao.dto.TobaccoInventoryContextDTO;
import com.office.yancao.dto.UserClassDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.admin.TobaccoInventory;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserOrgMapper;
import com.office.yancao.mapper.admin.TobaccoInventoryMapper;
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
public class TobaccoInventoryService {

    private final TobaccoInventoryMapper tobaccoInventoryMapper;
    private final UserOrgMapper userOrgMapper;
    private final UserMapper userMapper;

    public Map<String, Object> getRecentTwentyDaysData() {
        List<TobaccoInventory> inventories = tobaccoInventoryMapper.selectRecentTwentyDaysData();
        TobaccoInventory summary = tobaccoInventoryMapper.selectDailySummaryRecentTwentyDays();
        Map<String, Object> result = new HashMap<>();
        result.put("list", inventories);
        result.put("total", summary == null ? new TobaccoInventory() : summary);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long saveShellRecord(TobaccoInventorySaveDTO dto, Long userId) {
        validate(dto);

        // Serialize writes before checking duplicates so simultaneous submissions cannot create an unstable chain.
        tobaccoInventoryMapper.selectAllForUpdate();
        UserClassDTO classInfo = resolveClass(userId, dto.getClassId());
        if (tobaccoInventoryMapper.countByDateShiftClass(
                dto.getDate(),
                dto.getShift().trim(),
                classInfo.getOrgId()
        ) > 0) {
            throw new IllegalArgumentException("该日期、班次和班别已有记录，请勿重复提交");
        }

        TobaccoInventory record = new TobaccoInventory();
        applyEditableFields(record, dto, classInfo);
        record.setLeftoverLarge(0);
        record.setLeftoverSmall(0);
        record.setShellBalanceLarge(0);
        record.setShellBalanceSmall(0);

        String username = resolveUsername(userId);
        record.setCreatedBy(username);
        record.setUpdatedBy(record.getCreatedBy());
        tobaccoInventoryMapper.insert(record);
        recalculateBalances(username);
        return record.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long updateShellRecord(Long id, TobaccoInventorySaveDTO dto, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("记录ID不能为空");
        }
        validate(dto);

        tobaccoInventoryMapper.selectAllForUpdate();
        TobaccoInventory record = tobaccoInventoryMapper.selectByIdForUpdate(id);
        if (record == null) {
            throw new IllegalArgumentException("膨化烟丝记录不存在");
        }

        UserClassDTO classInfo = resolveClass(userId, dto.getClassId());
        if (tobaccoInventoryMapper.countByDateShiftClassExcludingId(
                dto.getDate(),
                dto.getShift().trim(),
                classInfo.getOrgId(),
                id
        ) > 0) {
            throw new IllegalArgumentException("该日期、班次和班别已有记录，请勿重复提交");
        }

        applyEditableFields(record, dto, classInfo);
        String username = resolveUsername(userId);
        record.setUpdatedBy(username);
        tobaccoInventoryMapper.update(record);
        recalculateBalances(username);
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteShellRecord(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("记录ID不能为空");
        }
        tobaccoInventoryMapper.selectAllForUpdate();
        TobaccoInventory record = tobaccoInventoryMapper.selectByIdForUpdate(id);
        if (record == null) {
            throw new IllegalArgumentException("膨化烟丝记录不存在");
        }

        tobaccoInventoryMapper.deleteById(id);
        recalculateBalances(resolveUsername(userId));
    }

    public TobaccoInventory selectByInventory(Long userId) {
        UserClassDTO classInfo = resolveClass(userId, null);
        return tobaccoInventoryMapper.selectByInventory();
    }

    public TobaccoInventory selectPrevious(Long userId, LocalDate date, String shift) {
        if (date == null || shift == null || shift.trim().isEmpty()) {
            throw new IllegalArgumentException("日期和班次不能为空");
        }
        UserClassDTO classInfo = resolveClass(userId, null);
        return tobaccoInventoryMapper.selectByInventory();
    }

    public TobaccoInventoryContextDTO getRecordContext(
            Long userId,
            LocalDate date,
            String shift) {
        if (date == null || shift == null || shift.trim().isEmpty()) {
            throw new IllegalArgumentException("日期和班次不能为空");
        }
        UserClassDTO classInfo = resolveClass(userId, null);
        TobaccoInventoryContextDTO result = new TobaccoInventoryContextDTO();
        result.setCurrent(tobaccoInventoryMapper.selectByDateShiftClass(
                classInfo.getOrgId(),
                date,
                shift.trim()
        ));
        result.setInventory(tobaccoInventoryMapper.selectByInventory());
        return result;
    }

    private UserClassDTO resolveClass(Long userId, Long requestedClassId) {
        UserClassDTO currentClass = userOrgMapper.selectPrimaryClassByUserId(userId, "team");
        if (currentClass != null
                && (requestedClassId == null
                || Objects.equals(currentClass.getOrgId(), requestedClassId))) {
            return currentClass;
        }

        if (requestedClassId != null && userMapper.canCreateUser(userId)) {
            OrgOptionDTO selected = userOrgMapper.selectOrgById(requestedClassId);
            if (selected == null || !"team".equals(selected.getOrgType())) {
                throw new IllegalArgumentException("所选班组不存在");
            }
            UserClassDTO result = new UserClassDTO();
            result.setUserId(userId);
            result.setOrgId(selected.getId());
            result.setOrgName(selected.getOrgName());
            result.setOrgType(selected.getOrgType());
            return result;
        }

        if (currentClass != null) {
            throw new IllegalArgumentException("只能录入本人所属班组的数据");
        }
        throw new IllegalArgumentException("当前用户未配置班组，请联系管理员");
    }

    private void validate(TobaccoInventorySaveDTO dto) {
        if (dto == null || dto.getDate() == null) {
            throw new IllegalArgumentException("日期不能为空");
        }
        if (dto.getShift() == null || dto.getShift().trim().isEmpty()) {
            throw new IllegalArgumentException("班次不能为空");
        }
        String shift = dto.getShift().trim();
        if (!"白班".equals(shift) && !"中班".equals(shift) && !"晚班".equals(shift)) {
            throw new IllegalArgumentException("班次必须为白班、中班或晚班");
        }
        validateNonNegative(dto.getIncomingLarge(), "来料大箱");
        validateNonNegative(dto.getIncomingSmall(), "来料小箱");
        validateNonNegative(dto.getDosingLarge(), "加料大箱");
        validateNonNegative(dto.getDosingSmall(), "加料小箱");
        validateNonNegative(dto.getShellLargePulled(), "拉西库大箱皮");
        validateNonNegative(dto.getShellSmallPulled(), "拉西库小箱皮");
    }

    private void validateNonNegative(Integer value, String label) {
        if (value != null && value < 0) {
            throw new IllegalArgumentException(label + "数量不能为负数");
        }
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private void applyEditableFields(
            TobaccoInventory record,
            TobaccoInventorySaveDTO dto,
            UserClassDTO classInfo) {
        record.setDate(dto.getDate());
        record.setShift(dto.getShift().trim());
        record.setClassId(classInfo.getOrgId());
        record.setClassName(classInfo.getOrgName());
        record.setIncomingLarge(value(dto.getIncomingLarge()));
        record.setIncomingSmall(value(dto.getIncomingSmall()));
        record.setDosingLarge(value(dto.getDosingLarge()));
        record.setDosingSmall(value(dto.getDosingSmall()));
        record.setShellLargePulled(value(dto.getShellLargePulled()));
        record.setShellSmallPulled(value(dto.getShellSmallPulled()));
    }

    private void recalculateBalances(String username) {
        List<TobaccoInventory> records = tobaccoInventoryMapper.selectAllForUpdate();
        int leftoverLarge = 0;
        int leftoverSmall = 0;
        int shellBalanceLarge = 0;
        int shellBalanceSmall = 0;

        for (TobaccoInventory record : records) {
            leftoverLarge += value(record.getIncomingLarge()) - value(record.getDosingLarge());
            leftoverSmall += value(record.getIncomingSmall()) - value(record.getDosingSmall());
            shellBalanceLarge += value(record.getDosingLarge()) - value(record.getShellLargePulled());
            shellBalanceSmall += value(record.getDosingSmall()) - value(record.getShellSmallPulled());

            record.setLeftoverLarge(leftoverLarge);
            record.setLeftoverSmall(leftoverSmall);
            record.setShellBalanceLarge(shellBalanceLarge);
            record.setShellBalanceSmall(shellBalanceSmall);
            tobaccoInventoryMapper.updateBalances(
                    record.getId(),
                    leftoverLarge,
                    leftoverSmall,
                    shellBalanceLarge,
                    shellBalanceSmall,
                    username
            );
        }
    }

    private String resolveUsername(Long userId) {
        User user = userMapper.getUsersById(userId);
        return user == null ? null : user.getUsername();
    }
}
