package com.office.yancao.service;


import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.BlendDottleDTO;
import com.office.yancao.dto.ReceiveBagDTO;
import com.office.yancao.dto.ReceiveDottleDTO;
import com.office.yancao.entity.DottleBag;
import com.office.yancao.entity.DottleBatch;
import com.office.yancao.entity.DottleOperation;
import com.office.yancao.mapper.DottleBagMapper;
import com.office.yancao.mapper.DottleBatchMapper;
import com.office.yancao.mapper.DottleOperationMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.entity.WorkOrderTask;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
@RequiredArgsConstructor
public class DottleBatchService {

    private static final int EXPIRE_DAYS = 30;

    private final DottleBatchMapper batchMapper;
    private final DottleOperationMapper operationMapper;
    private final DottleBagMapper bagMapper;
    private final DottleWordService dottleWordService;
    private final WorkOrderMapper workOrderMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long receiveTobacco(ReceiveDottleDTO receiveDTO) {
        validateReceiveDTO(receiveDTO);

        LocalDate receiveDate = receiveDTO.getReceiveDate() == null
                ? LocalDate.now()
                : receiveDTO.getReceiveDate();
        LocalDate expireDate = receiveDate.plusDays(EXPIRE_DAYS);
        int daysRemaining = calculateDaysRemaining(expireDate);

        BigDecimal gross = receiveDTO.getTotalWeight();

        // === 递减法：算每袋净重 + 箱内袋号 + 过期日 ===
        List<DottleBag> bags = buildBags(receiveDTO, receiveDate, gross);

        // === 回填净重 / 袋数（按最后剩余说明）===
        int[] bagsCount = new int[1];
        BigDecimal netWeight = computeNetWeight(bags, gross, receiveDTO.getLastRemainType(), bagsCount);
        BigDecimal lastRemain = bags.isEmpty()
                ? gross
                : bags.get(bags.size() - 1).getGrossAfterKg();

        DottleBatch batch = new DottleBatch();

        batch.setBatchId(receiveDTO.getBatchId().trim());
        batch.setBrandId(receiveDTO.getBrandId().trim());
        batch.setReceiveDate(receiveDate);
        batch.setExpireDate(expireDate);
        batch.setTotalBags(bagsCount[0]);
        batch.setTotalWeight(gross);
        batch.setRemainingBags(bagsCount[0]);
        batch.setRemainingWeight(netWeight);
        batch.setStatus(calculateStatus(daysRemaining));
        batch.setDaysRemaining(daysRemaining);
        batch.setShiftType(receiveDTO.getShiftType().trim());
        batch.setOperator(receiveDTO.getOperator());
        batch.setNetWeightKg(netWeight);
        batch.setLastRemainKg(lastRemain);
        batch.setLastRemainType(normalizeLastRemainType(receiveDTO.getLastRemainType()));
        batch.setLastRemainNote(receiveDTO.getLastRemainNote());
        batch.setCreateTime(LocalDateTime.now());
        batch.setUpdateTime(LocalDateTime.now());

        batchMapper.insert(batch);

        // 落逐袋明细
        if (!bags.isEmpty()) {
            bags.forEach(b -> b.setBatchId(batch.getId()));
            bagMapper.batchInsert(bags);
        }

        // 记录操作
        DottleOperation operation = new DottleOperation();

        operation.setBatchId(batch.getId());
        operation.setOperationType(1); // 接收
        operation.setBagsUsed(bagsCount[0]);
        operation.setWeightUsed(netWeight);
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

        LocalDate receiveDate = receiveDTO.getReceiveDate() == null
                ? batch.getReceiveDate()
                : receiveDTO.getReceiveDate();
        LocalDate expireDate = receiveDate.plusDays(EXPIRE_DAYS);
        int daysRemaining = calculateDaysRemaining(expireDate);

        BigDecimal gross = receiveDTO.getTotalWeight();

        // 重算逐袋明细
        List<DottleBag> bags = buildBags(receiveDTO, receiveDate, gross);
        int[] bagsCount = new int[1];
        BigDecimal netWeight = computeNetWeight(bags, gross, receiveDTO.getLastRemainType(), bagsCount);
        BigDecimal lastRemain = bags.isEmpty()
                ? gross
                : bags.get(bags.size() - 1).getGrossAfterKg();

        batch.setBatchId(receiveDTO.getBatchId().trim());
        batch.setBrandId(receiveDTO.getBrandId().trim());
        batch.setReceiveDate(receiveDate);
        batch.setExpireDate(expireDate);
        batch.setTotalBags(bagsCount[0]);
        batch.setTotalWeight(gross);
        batch.setRemainingBags(bagsCount[0]);
        batch.setRemainingWeight(netWeight);
        batch.setStatus(calculateStatus(daysRemaining));
        batch.setDaysRemaining(daysRemaining);
        batch.setShiftType(receiveDTO.getShiftType().trim());
        batch.setOperator(receiveDTO.getOperator());
        batch.setNetWeightKg(netWeight);
        batch.setLastRemainKg(lastRemain);
        batch.setLastRemainType(normalizeLastRemainType(receiveDTO.getLastRemainType()));
        batch.setLastRemainNote(receiveDTO.getLastRemainNote());
        batchMapper.update(batch);

        // 重称：清旧明细再重插
        bagMapper.deleteByBatchId(id);
        if (!bags.isEmpty()) {
            bags.forEach(b -> b.setBatchId(id));
            bagMapper.batchInsert(bags);
        }

        operationMapper.updateReceiveOperation(
                id,
                bagsCount[0],
                netWeight,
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
        bagMapper.deleteByBatchId(id);
        operationMapper.deleteByBatchId(id);
        batchMapper.deleteById(id);
    }

    /**
     * 残烟丝掺兑扣减：扣减批次剩余袋数/重量，并写入操作记录。
     */
    @Transactional(rollbackFor = Exception.class)
    public void blendTobacco(BlendDottleDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (dto.getBatchDbId() == null) {
            throw new IllegalArgumentException("批次主键不能为空");
        }
        if (dto.getUsedBags() == null || dto.getUsedBags() <= 0) {
            throw new IllegalArgumentException("掺兑袋数必须大于0");
        }
        if (dto.getUsedWeight() == null
                || dto.getUsedWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("掺兑重量必须大于0");
        }

        // 按主键行锁锁定批次（精确锁定，避免多个 batch_id 相同的批次混淆）
        DottleBatch batch = batchMapper.selectByIdForUpdate(dto.getBatchDbId());
        if (batch == null) {
            throw new IllegalArgumentException("批次不存在或已用完：" + dto.getBatchDbId());
        }

        // 校验剩余库存
        int remainingBags = batch.getRemainingBags() == null ? 0 : batch.getRemainingBags();
        BigDecimal remainingWeight = batch.getRemainingWeight() == null
                ? BigDecimal.ZERO : batch.getRemainingWeight();
        if (dto.getUsedBags() > remainingBags) {
            throw new IllegalArgumentException(
                    "掺兑袋数(" + dto.getUsedBags() + ")超过剩余袋数(" + remainingBags + ")");
        }
        if (dto.getUsedWeight().compareTo(remainingWeight) > 0) {
            throw new IllegalArgumentException(
                    "掺兑重量(" + dto.getUsedWeight() + "kg)超过剩余重量(" + remainingWeight + "kg)");
        }

        // 扣减库存
        int newRemainingBags = remainingBags - dto.getUsedBags();
        BigDecimal newRemainingWeight = remainingWeight.subtract(dto.getUsedWeight());
        batchMapper.updateBatchRemaining(batch.getId(), newRemainingBags, newRemainingWeight);

        // 写入操作记录（operationType=2 掺兑）
        DottleOperation operation = new DottleOperation();
        operation.setBatchId(batch.getId());
        operation.setOperationType(2);
        operation.setBagsUsed(dto.getUsedBags());
        operation.setWeightUsed(dto.getUsedWeight());
        operation.setShiftType(dto.getShiftType() == null ? "" : dto.getShiftType().trim());
        operation.setOperator(dto.getOperator());
        operation.setOperationTime(LocalDateTime.now());
        operation.setRemark(dto.getNotes());
        // 记录本次实际勾选的袋子，供概况页精确回查剥制日期
        if (dto.getBagIds() != null && !dto.getBagIds().isEmpty()) {
            StringBuilder bagIds = new StringBuilder();
            for (Long bagId : dto.getBagIds()) {
                if (bagId == null) {
                    continue;
                }
                if (bagIds.length() > 0) {
                    bagIds.append(',');
                }
                bagIds.append(bagId);
            }
            operation.setBagIds(bagIds.toString());
        }
        operation.setCreateTime(LocalDateTime.now());
        operationMapper.insert(operation);

        // 联动更新工单岗位验证状态
        updateWorkOrderTask(dto);
    }

    /**
     * 掺兑成功后联动更新 work_order_task：
     * 累加 dataCount，达到 requiredCount 后将 status 从 PENDING 改为 OPERATOR_SUBMITTED。
     */
    private void updateWorkOrderTask(BlendDottleDTO dto) {
        if (dto.getTaskId() == null) {
            return; // 没有 taskId 说明不是从岗位验证入口进入的，跳过
        }
        WorkOrderTask task = workOrderMapper.selectTaskById(dto.getTaskId());
        if (task == null) {
            return;
        }
        int currentDataCount = task.getDataCount() == null ? 0 : task.getDataCount();
        int newDataCount = currentDataCount + 1; // 每次掺兑算一次上传
        int requiredCount = task.getRequiredCount() == null ? 1 : task.getRequiredCount();

        // 如果还在待提交状态，且 dataCount 达到 requiredCount，则推进到下一个审批步骤
        if ("PENDING".equals(task.getStatus()) && newDataCount >= requiredCount) {
            // 操作员已提交，状态变为 OPERATOR_SUBMITTED
            workOrderMapper.updateTaskOperator(
                task.getId(),
                null, // operatorId 留空（前端没传用户ID）
                task.getAssignedTeamCode(),
                task.getAssignedShiftDate(),
                task.getAssignedShiftType(),
                newDataCount,
                task.getVersion()
            );
        } else {
            // 仅累加 dataCount，状态不变
            workOrderMapper.updateTaskOperator(
                task.getId(),
                null,
                task.getAssignedTeamCode(),
                task.getAssignedShiftDate(),
                task.getAssignedShiftType(),
                newDataCount,
                task.getVersion()
            );
        }
    }

    /** 查询某批次的取袋记录（残烟丝标识单） */
    public List<DottleBag> listBags(Long batchId) {
        return bagMapper.selectByBatchId(batchId);
    }

    /** 按主键查批次详情（含牌号联表） */
    public DottleBatch getBatchDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("批次ID不能为空");
        }
        DottleBatch batch = batchMapper.selectDetailById(id);
        if (batch == null) {
            throw new IllegalArgumentException("残烟丝批次不存在");
        }
        return batch;
    }

    /** 生成残烟丝标识单 Word */
    public byte[] exportBagsWord(Long id) {
        DottleBatch batch = getBatchDetail(id);
        List<DottleBag> bags = bagMapper.selectByBatchId(id);
        return dottleWordService.generate(batch, bags);
    }

    /**
     * 递减法：根据前端传入的逐袋剩余读数，计算每袋净重/箱内袋号/过期日。
     */
    private List<DottleBag> buildBags(ReceiveDottleDTO dto, LocalDate receiveDate, BigDecimal gross) {
        List<ReceiveBagDTO> rawBags = dto.getBags();
        List<DottleBag> bags = new ArrayList<>();
        if (rawBags == null || rawBags.isEmpty()) {
            return bags;
        }

        BigDecimal prev = gross;
        Map<Integer, Integer> boxCounter = new HashMap<>();
        int seq = 0;
        String shift = dto.getShiftType() == null ? "" : dto.getShiftType().trim();
        String operator = dto.getOperator();

        for (ReceiveBagDTO r : rawBags) {
            BigDecimal after = r.getRemainKg();
            if (after == null || after.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("剩余重量不能为空/为负");
            }
            if (after.compareTo(prev) > 0) {
                throw new IllegalArgumentException("第" + (seq + 1) + "袋剩余不能大于上一次剩余");
            }

            seq++;
            int box = r.getBoxNo() == null ? 1 : r.getBoxNo();
            int inBox = boxCounter.merge(box, 1, Integer::sum);
            LocalDate peel = r.getPeelDate() == null ? receiveDate : r.getPeelDate();

            DottleBag b = new DottleBag();
            b.setSeq(seq);
            b.setBoxNo(box);
            b.setBagInBox(inBox);
            b.setGrossBeforeKg(prev);
            b.setGrossAfterKg(after);
            b.setBagWeightKg(prev.subtract(after).max(BigDecimal.ZERO));
            b.setPeelDate(peel);
            b.setExpireDate(peel.plusDays(EXPIRE_DAYS));
            b.setReceiveDate(receiveDate);
            b.setShiftType(shift);
            b.setOperator(operator);
            bags.add(b);

            prev = after;
        }
        return bags;
    }

    /**
     * 按最后剩余说明，回填袋数与净重。
     * bagsCountHolder[0] 输出袋数；返回烟丝净重。
     */
    private BigDecimal computeNetWeight(List<DottleBag> bags, BigDecimal gross,
                                        String lastRemainType, int[] bagsCountHolder) {
        BigDecimal sumTaken = BigDecimal.ZERO;
        for (DottleBag b : bags) {
            sumTaken = sumTaken.add(b.getBagWeightKg());
        }

        if (bags.isEmpty()) {
            // 只填了总重、没逐袋称 → 整批按 1 袋计
            bagsCountHolder[0] = 1;
            return gross;
        }

        int bagsCount = bags.size();
        BigDecimal netWeight = sumTaken;
        BigDecimal lastRemain = bags.get(bags.size() - 1).getGrossAfterKg();

        if ("lastbag".equals(lastRemainType) && lastRemain.compareTo(BigDecimal.ZERO) > 0) {
            bagsCount += 1;             // 最后一袋烟丝计入
            netWeight = netWeight.add(lastRemain);
        }
        // packaging / other → 不计入袋数与净重

        bagsCountHolder[0] = bagsCount;
        return netWeight;
    }

    private String normalizeLastRemainType(String type) {
        if (type == null) {
            return null;
        }
        String t = type.trim();
        if ("packaging".equals(t) || "lastbag".equals(t) || "other".equals(t)) {
            return t;
        }
        return null;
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
