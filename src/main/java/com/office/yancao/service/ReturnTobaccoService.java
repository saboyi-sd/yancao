package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.ReturnTobaccoBlendDTO;
import com.office.yancao.dto.ReturnTobaccoReceiveDTO;
import com.office.yancao.dto.ReturnTobaccoShipDTO;
import com.office.yancao.dto.ReturnTobaccoStockBatchDTO;
import com.office.yancao.entity.ReturnTobacco;
import com.office.yancao.entity.ReturnTobaccoBox;
import com.office.yancao.mapper.ReturnTobaccoBoxMapper;
import com.office.yancao.mapper.ReturnTobaccoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 回退烟丝：接收登记、掺兑扣箱、库存与记录查询
 */
@Service
@RequiredArgsConstructor
public class ReturnTobaccoService {

    public static final String KIND_RECEIVE = "receive";
    public static final String KIND_BLEND = "blend";
    public static final String KIND_SHIP = "ship";

    private static final int EXPIRE_DAYS = 30;
    private static final List<String> BOX_TYPES = Arrays.asList("木箱", "纸箱");

    private final ReturnTobaccoMapper recordMapper;
    private final ReturnTobaccoBoxMapper boxMapper;

    /** App：接收登记，返回记录ID */
    @Transactional(rollbackFor = Exception.class)
    public Long receive(ReturnTobaccoReceiveDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (isBlank(dto.getBrandId())) {
            throw new IllegalArgumentException("请选择牌号");
        }
        if (isBlank(dto.getBatchId())) {
            throw new IllegalArgumentException("请填写批次号");
        }
        String boxType = normalizeBoxType(dto.getBoxType());
        LocalDate returnDate = dto.getReturnDate() == null ? LocalDate.now() : dto.getReturnDate();

        List<ReturnTobaccoBox> boxes = new ArrayList<>();
        BigDecimal boxWeightSum = BigDecimal.ZERO;
        if (dto.getBoxes() != null) {
            for (ReturnTobaccoReceiveDTO.BoxItem item : dto.getBoxes()) {
                if (item == null || isBlank(item.getBoxNo())) {
                    continue;
                }
                BigDecimal weight = item.getWeight() == null ? BigDecimal.ZERO : item.getWeight();
                if (weight.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException("箱子重量不能为负数");
                }
                ReturnTobaccoBox box = new ReturnTobaccoBox();
                box.setBatchId(dto.getBatchId().trim());
                box.setBoxNo(item.getBoxNo().trim());
                box.setWeight(weight);
                boxes.add(box);
                boxWeightSum = boxWeightSum.add(weight);
            }
        }

        int totalCount = dto.getTotalCount() == null || dto.getTotalCount() <= 0
                ? boxes.size()
                : dto.getTotalCount();
        BigDecimal totalWeight = dto.getTotalWeight() == null || dto.getTotalWeight().compareTo(BigDecimal.ZERO) <= 0
                ? boxWeightSum
                : dto.getTotalWeight();
        if (totalCount <= 0) {
            throw new IllegalArgumentException("请填写数量或添加箱明细");
        }
        if (totalWeight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("请填写重量或添加箱明细");
        }

        // 未逐箱录入时，按总数量自动生成箱子，保证该批次后续可被掺兑勾选
        if (boxes.isEmpty()) {
            boxes = buildAutoBoxes(dto.getBatchId().trim(), totalCount, totalWeight);
        }

        ReturnTobacco record = new ReturnTobacco();
        record.setKind(KIND_RECEIVE);
        record.setBatchId(dto.getBatchId().trim());
        record.setBrandId(dto.getBrandId().trim());
        record.setBrandName(dto.getBrandName());
        record.setBoxType(boxType);
        record.setTotalCount(totalCount);
        record.setTotalWeight(totalWeight);
        record.setReturnDate(returnDate);
        record.setExpireDate(returnDate.plusDays(EXPIRE_DAYS));
        record.setShiftType(dto.getShiftType());
        record.setOperator(dto.getOperator());
        record.setRemark(dto.getRemark());
        recordMapper.insert(record);

        if (!boxes.isEmpty()) {
            boxes.forEach(box -> box.setRecordId(record.getId()));
            boxMapper.batchInsert(boxes);
        }
        return record.getId();
    }

    /** App：掺兑，勾选的箱子必须仍在接收库存中 */
    @Transactional(rollbackFor = Exception.class)
    public Long blend(ReturnTobaccoBlendDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (isBlank(dto.getTargetBrandId())) {
            throw new IllegalArgumentException("请选择目标牌号");
        }
        if (isBlank(dto.getTargetBatchId())) {
            throw new IllegalArgumentException("请选择目标批次");
        }
        if (isBlank(dto.getBrandId())) {
            throw new IllegalArgumentException("请选择掺入牌号");
        }
        List<String> batches = dto.getBatches() == null
                ? new ArrayList<>()
                : dto.getBatches().stream()
                        .filter(b -> !isBlank(b))
                        .map(String::trim)
                        .distinct()
                        .collect(Collectors.toList());
        if (batches.isEmpty()) {
            throw new IllegalArgumentException("请选择掺入批次");
        }
        if (dto.getBoxes() == null || dto.getBoxes().isEmpty()) {
            throw new IllegalArgumentException("请勾选箱子");
        }
        String boxType = normalizeBoxType(dto.getBoxType());

        // 以库存数据为准校验箱子是否仍然可用
        Map<String, ReturnTobaccoBox> remainMap = new HashMap<>();
        for (ReturnTobaccoBox box : recordMapper.selectRemainingBoxes(dto.getBrandId().trim(), boxType, batches)) {
            remainMap.put(boxKey(box.getBatchId(), box.getBoxNo()), box);
        }

        List<ReturnTobaccoBox> boxes = new ArrayList<>();
        BigDecimal totalWeight = BigDecimal.ZERO;
        Set<String> usedKeys = new LinkedHashSet<>();
        for (ReturnTobaccoBlendDTO.BoxItem item : dto.getBoxes()) {
            if (item == null || isBlank(item.getBoxNo())) {
                continue;
            }
            String batchId = isBlank(item.getBatchId()) ? batches.get(0) : item.getBatchId().trim();
            String key = boxKey(batchId, item.getBoxNo());
            ReturnTobaccoBox stockBox = remainMap.get(key);
            if (stockBox == null) {
                throw new IllegalArgumentException("箱子 " + item.getBoxNo() + " 已掺兑或不在库存中");
            }
            if (!usedKeys.add(key)) {
                continue;
            }
            ReturnTobaccoBox box = new ReturnTobaccoBox();
            box.setBatchId(batchId);
            box.setBoxNo(item.getBoxNo().trim());
            box.setWeight(stockBox.getWeight());
            boxes.add(box);
            totalWeight = totalWeight.add(stockBox.getWeight() == null ? BigDecimal.ZERO : stockBox.getWeight());
        }
        if (boxes.isEmpty()) {
            throw new IllegalArgumentException("请勾选箱子");
        }

        ReturnTobacco record = new ReturnTobacco();
        record.setKind(KIND_BLEND);
        record.setBatchId(String.join(",", batches));
        record.setBrandId(dto.getBrandId().trim());
        record.setBrandName(dto.getBrandName());
        record.setBoxType(boxType);
        record.setTotalCount(boxes.size());
        record.setTotalWeight(totalWeight);
        record.setReturnDate(LocalDate.now());
        record.setShiftType(dto.getShiftType());
        record.setTargetBrandId(dto.getTargetBrandId().trim());
        record.setTargetBrandName(dto.getTargetBrandName());
        record.setTargetBatchId(dto.getTargetBatchId().trim());
        record.setOperator(dto.getOperator());
        record.setRemark(dto.getRemark());
        recordMapper.insert(record);

        boxes.forEach(box -> box.setRecordId(record.getId()));
        boxMapper.batchInsert(boxes);
        return record.getId();
    }

    /** App：退走登记（牌号 + 批次 + 箱数） */
    @Transactional(rollbackFor = Exception.class)
    public Long ship(ReturnTobaccoShipDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (isBlank(dto.getBrandId())) {
            throw new IllegalArgumentException("请选择牌号");
        }
        if (isBlank(dto.getBatchId())) {
            throw new IllegalArgumentException("请选择批次");
        }
        if (dto.getCount() == null || dto.getCount() <= 0) {
            throw new IllegalArgumentException("请填写退走箱数");
        }

        String brandId = dto.getBrandId().trim();
        String batchId = dto.getBatchId().trim();
        String boxType = normalizeBoxType(dto.getBoxType());

        // 先进先出：取该批次最早入库、且尚未掺兑/退走的箱子
        ensureBoxes(brandId, boxType);
        List<ReturnTobaccoBox> remaining = recordMapper.selectRemainingBoxes(
                brandId, boxType, Collections.singletonList(batchId));
        if (remaining.size() < dto.getCount()) {
            throw new IllegalArgumentException(
                    "该批次剩余 " + remaining.size() + " 箱，不足 " + dto.getCount() + " 箱");
        }
        List<ReturnTobaccoBox> taken = new ArrayList<>(remaining.subList(0, dto.getCount()));
        BigDecimal totalWeight = taken.stream()
                .map(box -> box.getWeight() == null ? BigDecimal.ZERO : box.getWeight())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        ReturnTobacco record = new ReturnTobacco();
        record.setKind(KIND_SHIP);
        record.setBatchId(batchId);
        record.setBrandId(brandId);
        record.setBrandName(dto.getBrandName());
        record.setBoxType(boxType);
        record.setTotalCount(taken.size());
        record.setTotalWeight(totalWeight);
        record.setReturnDate(LocalDate.now());
        record.setShiftType(dto.getShiftType());
        record.setOperator(dto.getOperator());
        record.setRemark(dto.getRemark());
        recordMapper.insert(record);

        // 记录被退走的箱子，后续库存与掺兑据此扣减
        taken.forEach(box -> box.setRecordId(record.getId()));
        boxMapper.batchInsert(taken);
        return record.getId();
    }

    /** App：回退记录（含箱子明细） */
    public List<ReturnTobacco> list(String kind, String brandId) {
        List<ReturnTobacco> records = recordMapper.selectList(kind, brandId);
        fillBoxes(records);
        // 未录每箱明细的历史接收记录：剩余量按接收总量展示，避免在库存里消失
        for (ReturnTobacco record : records) {
            if (!KIND_RECEIVE.equals(record.getKind())) {
                continue;
            }
            boolean noBox = record.getBoxes() == null || record.getBoxes().isEmpty();
            boolean noRemaining = record.getRemainingCount() == null || record.getRemainingCount() <= 0;
            if (noBox && noRemaining) {
                record.setRemainingCount(record.getTotalCount() == null ? 0 : record.getTotalCount());
                record.setRemainingWeight(record.getTotalWeight() == null ? BigDecimal.ZERO : record.getTotalWeight());
            }
        }
        return records;
    }

    /** 管理端分页 */
    public PageInfo<ReturnTobacco> page(String kind, String brandId, String boxType, String keyword,
                                        int pageNum, int pageSize) {
        Map<String, Object> params = new HashMap<>();
        params.put("kind", kind);
        params.put("brandId", brandId);
        params.put("boxType", boxType);
        params.put("keyword", keyword);
        PageHelper.startPage(pageNum, pageSize);
        List<ReturnTobacco> list = recordMapper.selectPage(params);
        PageInfo<ReturnTobacco> pageInfo = new PageInfo<>(list);
        fillBoxes(pageInfo.getList());
        return pageInfo;
    }

    public ReturnTobacco detail(Long id) {
        ReturnTobacco record = id == null ? null : recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("回退烟丝记录不存在");
        }
        List<ReturnTobacco> single = new ArrayList<>();
        single.add(record);
        fillBoxes(single);
        return record;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ReturnTobacco record = id == null ? null : recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("回退烟丝记录不存在");
        }
        boxMapper.deleteByRecordId(id);
        recordMapper.logicDelete(id);
    }

    /** 接收库存批次（剩余箱子汇总） */
    @Transactional(rollbackFor = Exception.class)
    public List<ReturnTobaccoStockBatchDTO> stockBatches(String brandId, String boxType) {
        if (isBlank(brandId)) {
            return new ArrayList<>();
        }
        String type = normalizeBoxType(boxType);
        ensureBoxes(brandId.trim(), type);
        return recordMapper.selectStockBatches(brandId.trim(), type);
    }

    /** 接收库存剩余箱子 */
    @Transactional(rollbackFor = Exception.class)
    public List<ReturnTobaccoBox> stockBoxes(String brandId, String boxType, String batchIds) {
        if (isBlank(brandId)) {
            return new ArrayList<>();
        }
        String type = normalizeBoxType(boxType);
        ensureBoxes(brandId.trim(), type);
        List<String> batches = new ArrayList<>();
        if (!isBlank(batchIds)) {
            for (String item : batchIds.split(",")) {
                if (!isBlank(item)) {
                    batches.add(item.trim());
                }
            }
        }
        return recordMapper.selectRemainingBoxes(brandId.trim(), type, batches);
    }

    /** 历史数据自愈：为没有箱明细的接收记录按总数量补 1..N 箱，保证能参与掺兑勾选 */
    private void ensureBoxes(String brandId, String boxType) {
        List<ReturnTobacco> pending = recordMapper.selectReceiveWithoutBoxes(brandId, boxType);
        for (ReturnTobacco record : pending) {
            int count = record.getTotalCount() == null ? 0 : record.getTotalCount();
            BigDecimal weight = record.getTotalWeight() == null ? BigDecimal.ZERO : record.getTotalWeight();
            if (count <= 0 || weight.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            List<ReturnTobaccoBox> boxes = buildAutoBoxes(record.getBatchId(), count, weight);
            boxes.forEach(box -> box.setRecordId(record.getId()));
            boxMapper.batchInsert(boxes);
        }
    }

    private void fillBoxes(List<ReturnTobacco> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> ids = records.stream().map(ReturnTobacco::getId).collect(Collectors.toList());
        List<ReturnTobaccoBox> boxes = boxMapper.selectByRecordIds(ids);
        Map<Long, List<ReturnTobaccoBox>> grouped = boxes.stream()
                .collect(Collectors.groupingBy(ReturnTobaccoBox::getRecordId));
        for (ReturnTobacco record : records) {
            record.setBoxes(grouped.getOrDefault(record.getId(), new ArrayList<>()));
        }
    }

    private String boxKey(String batchId, String boxNo) {
        return (batchId == null ? "" : batchId.trim()) + "|" + (boxNo == null ? "" : boxNo.trim());
    }

    /** 未录入每箱明细时，按总数量/总重量自动生成箱子（重量均分，末箱取余量） */
    private List<ReturnTobaccoBox> buildAutoBoxes(String batchId, int totalCount, BigDecimal totalWeight) {
        List<ReturnTobaccoBox> boxes = new ArrayList<>();
        BigDecimal unit = totalWeight.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);
        BigDecimal remain = totalWeight;
        for (int i = 1; i <= totalCount; i++) {
            BigDecimal weight = i == totalCount ? remain : unit;
            ReturnTobaccoBox box = new ReturnTobaccoBox();
            box.setBatchId(batchId);
            box.setBoxNo(String.valueOf(i));
            box.setWeight(weight.max(BigDecimal.ZERO));
            boxes.add(box);
            remain = remain.subtract(weight);
        }
        return boxes;
    }

    private String normalizeBoxType(String boxType) {
        if (isBlank(boxType)) {
            return BOX_TYPES.get(0);
        }
        String type = boxType.trim();
        if (!BOX_TYPES.contains(type)) {
            throw new IllegalArgumentException("类别只能是木箱或纸箱");
        }
        return type;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
