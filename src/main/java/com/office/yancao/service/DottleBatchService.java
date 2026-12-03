package com.office.yancao.service;


import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.ReceiveDottleDTO;
import com.office.yancao.entity.DottleBatch;
import com.office.yancao.entity.DottleOperation;
import com.office.yancao.mapper.DottleBatchMapper;
import com.office.yancao.mapper.DottleOperationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
@RequiredArgsConstructor
public class DottleBatchService {

    private final DottleBatchMapper batchMapper;
    private final DottleOperationMapper operationMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long receiveTobacco(ReceiveDottleDTO receiveDTO) {
        validateReceiveDTO(receiveDTO);

        LocalDate receiveDate = receiveDTO.getReceiveDate() == null
                ? LocalDate.now()
                : receiveDTO.getReceiveDate();
        LocalDate expireDate = receiveDate.plusDays(30);
        int daysRemaining = calculateDaysRemaining(expireDate);

        DottleBatch batch = new DottleBatch();

        batch.setBatchId(receiveDTO.getBatchId().trim());
        batch.setBrandId(receiveDTO.getBrandId().trim());
        batch.setReceiveDate(receiveDate);
        batch.setExpireDate(expireDate);
        batch.setTotalBags(receiveDTO.getTotalBags());
        batch.setTotalWeight(receiveDTO.getTotalWeight());
        batch.setRemainingBags(receiveDTO.getTotalBags());
        batch.setRemainingWeight(receiveDTO.getTotalWeight());
        batch.setStatus(calculateStatus(daysRemaining));
        batch.setDaysRemaining(daysRemaining);
        batch.setShiftType(receiveDTO.getShiftType().trim());
        batch.setOperator(receiveDTO.getOperator());
        batch.setCreateTime(LocalDateTime.now());
        batch.setUpdateTime(LocalDateTime.now());

        batchMapper.insert(batch);

        // 记录操作
        DottleOperation operation = new DottleOperation();

        operation.setBatchId(batch.getId());
        operation.setOperationType(1); // 接收
        operation.setBagsUsed(receiveDTO.getTotalBags());
        operation.setWeightUsed(receiveDTO.getTotalWeight());
        operation.setShiftType(receiveDTO.getShiftType().trim());
        operation.setOperator(receiveDTO.getOperator());
        operation.setOperationTime(LocalDateTime.now());

        operation.setRemark(receiveDTO.getRemark());
        operation.setCreateTime(LocalDateTime.now());

        operationMapper.insert(operation);
        return batch.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long updateBatch(Long id, ReceiveDottleDTO receiveDTO) {
        if (id == null) {
            throw new IllegalArgumentException("批次ID不能为空");
        }
        validateReceiveDTO(receiveDTO);

        DottleBatch batch = batchMapper.selectByIdForUpdate(id);
        if (batch == null) {
            throw new IllegalArgumentException("残烟丝批次不存在");
        }

        int usedBags = Math.max(0, value(batch.getTotalBags()) - value(batch.getRemainingBags()));
        int remainingBags = receiveDTO.getTotalBags() - usedBags;
        if (remainingBags < 0) {
            throw new IllegalArgumentException("总袋数不能小于已使用袋数");
        }

        BigDecimal usedWeight = value(batch.getTotalWeight())
                .subtract(value(batch.getRemainingWeight()))
                .max(BigDecimal.ZERO);
        BigDecimal remainingWeight = receiveDTO.getTotalWeight().subtract(usedWeight);
        if (remainingWeight.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("总重量不能小于已使用重量");
        }

        LocalDate receiveDate = receiveDTO.getReceiveDate() == null
                ? batch.getReceiveDate()
                : receiveDTO.getReceiveDate();
        LocalDate expireDate = receiveDate.plusDays(30);
        int daysRemaining = calculateDaysRemaining(expireDate);

        batch.setBatchId(receiveDTO.getBatchId().trim());
        batch.setBrandId(receiveDTO.getBrandId().trim());
        batch.setReceiveDate(receiveDate);
        batch.setExpireDate(expireDate);
        batch.setTotalBags(receiveDTO.getTotalBags());
        batch.setTotalWeight(receiveDTO.getTotalWeight());
        batch.setRemainingBags(remainingBags);
        batch.setRemainingWeight(remainingWeight);
        batch.setStatus(calculateStatus(daysRemaining));
        batch.setDaysRemaining(daysRemaining);
        batch.setShiftType(receiveDTO.getShiftType().trim());
        batch.setOperator(receiveDTO.getOperator());
        batchMapper.update(batch);

        operationMapper.updateReceiveOperation(
                id,
                receiveDTO.getTotalBags(),
                receiveDTO.getTotalWeight(),
                receiveDTO.getShiftType().trim(),
                receiveDTO.getOperator(),
                receiveOperationTime(receiveDate, receiveDTO.getShiftType()),
                receiveDTO.getRemark()
        );
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("批次ID不能为空");
        }
        DottleBatch batch = batchMapper.selectByIdForUpdate(id);
        if (batch == null) {
            throw new IllegalArgumentException("残烟丝批次不存在");
        }
        operationMapper.deleteByBatchId(id);
        batchMapper.deleteById(id);
    }

    public List<DottleBatch> selectDottleList(String brandId) {
        List<DottleBatch> dottleBatches = batchMapper.selectBatchList(brandId);
        return dottleBatches;
    }

    public List<DottleOperation> queryDayDottle() {
        LocalDate date = LocalDate.now();
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay().minusSeconds(1); // 23:59:59
        List<DottleOperation> dottleOperations = operationMapper.selectSummary(2, start, end);
        return dottleOperations;
    }

    public PageInfo<DottleBatch> queryAdminBatch(String brandId, String status, String sortField, String sortOrder, int page, int pageSize) {
        // 使用PageHelper进行分页
        PageHelper.startPage(page, pageSize);
        // 构建查询参数Map
        Map<String, Object> params = new HashMap<>();
        params.put("brandId", brandId);
        params.put("status", status);
        params.put("sortField", sortField);
        params.put("sortOrder", sortOrder);


        // 执行查询
        List<DottleBatch> batches = batchMapper.queryAdminBatch(params);
        return new PageInfo<>(batches);
    }

    public void updateBatchStatusDaily() {
        int updated = batchMapper.updateStatusAndDaysRemaining();
    }

    public List<DottleOperation> queryOperationBatch() {
       return operationMapper.queryRecentWeekOperations();
    }

    public List<DottleBatch> queryExpireBatch() {
        return batchMapper.queryExpireBatch();
    }

    private void validateReceiveDTO(ReceiveDottleDTO receiveDTO) {
        if (receiveDTO == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (receiveDTO.getBatchId() == null || receiveDTO.getBatchId().trim().isEmpty()) {
            throw new IllegalArgumentException("批次号不能为空");
        }
        if (receiveDTO.getBrandId() == null || receiveDTO.getBrandId().trim().isEmpty()) {
            throw new IllegalArgumentException("牌号不能为空");
        }
        if (receiveDTO.getTotalBags() == null || receiveDTO.getTotalBags() <= 0) {
            throw new IllegalArgumentException("总袋数必须大于0");
        }
        if (receiveDTO.getTotalWeight() == null
                || receiveDTO.getTotalWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("总重量必须大于0");
        }
        if (receiveDTO.getShiftType() == null || receiveDTO.getShiftType().trim().isEmpty()) {
            throw new IllegalArgumentException("班次不能为空");
        }
    }

    private int calculateDaysRemaining(LocalDate expireDate) {
        return (int) ChronoUnit.DAYS.between(LocalDate.now(), expireDate);
    }

    private String calculateStatus(int daysRemaining) {
        if (daysRemaining < 0) {
            return "expired";
        }
        if (daysRemaining < 4) {
            return "warning";
        }
        return "normal";
    }

    private LocalDateTime receiveOperationTime(LocalDate receiveDate, String shiftType) {
        int hour = "2".equals(shiftType) || "中班".equals(shiftType) ? 20 : 8;
        return receiveDate.atTime(hour, 0);
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
