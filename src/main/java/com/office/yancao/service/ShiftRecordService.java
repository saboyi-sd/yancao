package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.BoxRecordDetailDTO;
import com.office.yancao.dto.BoxRecordContextDTO;
import com.office.yancao.dto.BoxRecordListDTO;
import com.office.yancao.dto.BoxSettlementQueryDTO;
import com.office.yancao.dto.RecordSubmitReqDTO;
import com.office.yancao.dto.UsageItem;
import com.office.yancao.dto.UserClassDTO;
import com.office.yancao.entity.DailyShiftRecord;
import com.office.yancao.entity.UsageDetail;
import com.office.yancao.mapper.DailyShiftRecordMapper;
import com.office.yancao.mapper.UsageDetailMapper;
import com.office.yancao.mapper.UserOrgMapper;
import lombok.RequiredArgsConstructor;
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
public class ShiftRecordService {

    private static final String MATERIAL_PRODUCTION_BOX = "produceBox";
    private static final String MATERIAL_USED_BOX = "useBox";
    private static final String MATERIAL_USED_BOARD = "board";

    private final DailyShiftRecordMapper recordMapper;
    private final UsageDetailMapper usageMapper;
    private final UserOrgMapper userOrgMapper;

    @Transactional(rollbackFor = Exception.class)
    public Boolean submitRecord(RecordSubmitReqDTO dto, Long operatorId) {
        dto.setClasses(resolveCurrentClass(operatorId));
        createSettlement(dto, operatorId);
        return true;
    }

    public DailyShiftRecord selectByDateAndShift() {
        LocalDateTime currentStart = LocalDate.now().atStartOfDay();
        return recordMapper.selectLatestBefore(currentStart);
    }

    public PageInfo<BoxRecordListDTO> selectBoxSettlementRecords(BoxSettlementQueryDTO queryDTO) {
        int page = queryDTO.getPage() == null || queryDTO.getPage() < 1 ? 1 : queryDTO.getPage();
        int pageSize = queryDTO.getPageSize() == null || queryDTO.getPageSize() < 1
                ? 10 : queryDTO.getPageSize();
        PageHelper.startPage(page, pageSize);
        List<BoxRecordListDTO> records = recordMapper.selectBoxSettlementRecords(
                queryDTO.getClasses(),
                queryDTO.getStartDate(),
                queryDTO.getEndDate()
        );
        return new PageInfo<>(records);
    }

    public BoxRecordDetailDTO getSettlementDetail(Long id) {
        DailyShiftRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("箱皮记录不存在");
        }

        BoxRecordDetailDTO detail = new BoxRecordDetailDTO();
        detail.setId(record.getId());
        detail.setRecordDate(record.getRecordDate());
        detail.setClasses(record.getClasses());
        detail.setProductionBox(defaultNumber(record.getProductionBox()));
        detail.setProductionBoard(defaultNumber(record.getProductionBoard()));
        detail.setSurplusBox(defaultNumber(record.getSurplusBox()));
        detail.setSurplusBoard(defaultNumber(record.getSurplusBoard()));
        detail.setYesterdaySurplusBox(defaultNumber(record.getYesterdaySurplusBox()));
        detail.setYesterdaySurplusBoard(defaultNumber(record.getYesterdaySurplusBoard()));
        detail.setCreatedId(record.getCreatedId());
        detail.setCreatedTime(record.getCreatedTime());

        List<UsageDetail> details = usageMapper.selectByRecordId(id);
        List<UsageItem> productionItems = toUsageItems(details, MATERIAL_PRODUCTION_BOX);
        if (productionItems.isEmpty()
                && defaultNumber(record.getProductionBox()) > 0) {
            UsageItem historicalItem = new UsageItem();
            historicalItem.setType("历史汇总");
            historicalItem.setQuantity(record.getProductionBox());
            historicalItem.setRemark("旧记录无生产明细");
            productionItems.add(historicalItem);
        }
        detail.setProductionBoxDetails(productionItems);
        detail.setBoxUsageDetails(toUsageItems(details, MATERIAL_USED_BOX));
        detail.setBoardUsageDetails(toUsageItems(details, MATERIAL_USED_BOARD));
        detail.setUsedBox(usageMapper.sumQuantity(id, MATERIAL_USED_BOX));
        detail.setUsedBoard(usageMapper.sumQuantity(id, MATERIAL_USED_BOARD));
        return detail;
    }

    public DailyShiftRecord getPreviousRecord(String classes, LocalDate date) {
        if (date == null) {
            return null;
        }
        return recordMapper.selectLatestOnOrBeforeDate(date);
    }

    public BoxRecordContextDTO getRecordContext(Long operatorId, LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("日期不能为空");
        }
        String classes = resolveCurrentClass(operatorId);
        BoxRecordContextDTO context = new BoxRecordContextDTO();
        DailyShiftRecord current = recordMapper.selectByDateAndClass(date, classes);
        context.setCurrent(current);
        context.setInventory(current == null
                ? recordMapper.selectLatestOnOrBeforeDate(date)
                : recordMapper.selectLatestGlobalBeforeRecord(date, current.getId()));
        return context;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createSettlement(RecordSubmitReqDTO dto, Long operatorId) {
        validateRecord(dto);
        normalizeRecord(dto);
        if (recordMapper.selectTargetDateAndClass(dto.getDate(), dto.getClasses()) != null) {
            throw new IllegalArgumentException("该日期和班组已有记录，请勿重复提交");
        }

        DailyShiftRecord record = new DailyShiftRecord();
        record.setRecordDate(dto.getDate());
        record.setClasses(dto.getClasses());
        record.setCreatedId(operatorId);
        applyTotals(record, dto);
        recordMapper.insert(record);

        replaceUsageDetails(record.getId(), dto);
        recalculateAllRecords();
        return record.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateSettlement(Long id, RecordSubmitReqDTO dto) {
        DailyShiftRecord existing = recordMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException("箱皮记录不存在");
        }
        validateRecord(dto);
        normalizeRecord(dto);

        DailyShiftRecord duplicate = recordMapper.selectTargetDateAndClass(
                dto.getDate(),
                dto.getClasses()
        );
        if (duplicate != null && !Objects.equals(duplicate.getId(), id)) {
            throw new IllegalArgumentException("该日期和班组已有其他记录");
        }

        existing.setRecordDate(dto.getDate());
        existing.setClasses(dto.getClasses());
        applyTotals(existing, dto);
        recordMapper.update(existing);

        usageMapper.deleteByRecordId(id);
        insertUsageDetails(id, dto);
        recalculateAllRecords();
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteSettlement(Long id) {
        DailyShiftRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("箱皮记录不存在");
        }
        usageMapper.deleteByRecordId(id);
        recordMapper.deleteById(id);
        recalculateAllRecords();
    }

    private void applyTotals(DailyShiftRecord record, RecordSubmitReqDTO dto) {
        DailyShiftRecord previous = recordMapper.selectLatestGlobalBeforeRecord(
                dto.getDate(),
                record.getId()
        );
        int yesterdayBox = previous == null ? 0 : defaultNumber(previous.getSurplusBox());
        int yesterdayBoard = previous == null ? 0 : defaultNumber(previous.getSurplusBoard());
        int productionBox = sumItems(dto.getProductionBox());
        int productionBoard = defaultNumber(dto.getProductionBoard());
        int usedBox = sumItems(dto.getBoxUsage());
        int usedBoard = sumItems(dto.getBoardUsage());

        record.setProductionBox(productionBox);
        record.setProductionBoard(productionBoard);
        record.setYesterdaySurplusBox(yesterdayBox);
        record.setYesterdaySurplusBoard(yesterdayBoard);
        record.setSurplusBox(yesterdayBox + productionBox - usedBox - productionBoard);
        record.setSurplusBoard(yesterdayBoard + productionBoard - usedBoard);
    }

    private void replaceUsageDetails(Long recordId, RecordSubmitReqDTO dto) {
        usageMapper.deleteByRecordId(recordId);
        insertUsageDetails(recordId, dto);
    }

    private void insertUsageDetails(Long recordId, RecordSubmitReqDTO dto) {
        List<UsageDetail> details = new ArrayList<>();
        addUsageDetails(details, recordId, dto.getProductionBox(), MATERIAL_PRODUCTION_BOX);
        addUsageDetails(details, recordId, dto.getBoxUsage(), MATERIAL_USED_BOX);
        addUsageDetails(details, recordId, dto.getBoardUsage(), MATERIAL_USED_BOARD);
        if (!details.isEmpty()) {
            usageMapper.batchInsert(details);
        }
    }

    private void addUsageDetails(List<UsageDetail> target, Long recordId,
                                 List<UsageItem> source, String materialType) {
        for (UsageItem item : safeItems(source)) {
            int quantity = defaultNumber(item.getQuantity());
            if (quantity == 0) {
                continue;
            }
            UsageDetail detail = new UsageDetail();
            detail.setRecordId(recordId);
            detail.setMaterialType(materialType);
            detail.setUsageType(item.getType().trim());
            detail.setQuantity(quantity);
            detail.setRemark(item.getRemark());
            target.add(detail);
        }
    }

    private void recalculateAllRecords() {
        List<DailyShiftRecord> records = recordMapper.selectAllOrderByDate();
        int yesterdayBox = 0;
        int yesterdayBoard = 0;
        for (DailyShiftRecord record : records) {
            int productionBoard = defaultNumber(record.getProductionBoard());
            int usedBox = usageMapper.sumQuantity(record.getId(), MATERIAL_USED_BOX);
            int usedBoard = usageMapper.sumQuantity(record.getId(), MATERIAL_USED_BOARD);
            int surplusBox = yesterdayBox + defaultNumber(record.getProductionBox())
                    - usedBox - productionBoard;
            int surplusBoard = yesterdayBoard + productionBoard - usedBoard;

            if (!Objects.equals(record.getYesterdaySurplusBox(), yesterdayBox)
                    || !Objects.equals(record.getYesterdaySurplusBoard(), yesterdayBoard)
                    || !Objects.equals(record.getSurplusBox(), surplusBox)
                    || !Objects.equals(record.getSurplusBoard(), surplusBoard)) {
                record.setYesterdaySurplusBox(yesterdayBox);
                record.setYesterdaySurplusBoard(yesterdayBoard);
                record.setSurplusBox(surplusBox);
                record.setSurplusBoard(surplusBoard);
                recordMapper.updateBalances(record);
            }
            yesterdayBox = surplusBox;
            yesterdayBoard = surplusBoard;
        }
    }

    private List<UsageItem> toUsageItems(List<UsageDetail> details, String materialType) {
        List<UsageItem> items = new ArrayList<>();
        for (UsageDetail detail : details) {
            if (!materialType.equals(detail.getMaterialType())) {
                continue;
            }
            UsageItem item = new UsageItem();
            item.setType(detail.getUsageType());
            item.setQuantity(detail.getQuantity());
            item.setRemark(detail.getRemark());
            items.add(item);
        }
        return items;
    }

    private void validateRecord(RecordSubmitReqDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("提交内容不能为空");
        }
        if (dto.getDate() == null) {
            throw new IllegalArgumentException("记录日期不能为空");
        }
        if (dto.getClasses() == null || dto.getClasses().trim().isEmpty()) {
            throw new IllegalArgumentException("班组不能为空");
        }
        if (defaultNumber(dto.getProductionBoard()) < 0) {
            throw new IllegalArgumentException("纸板生产数量不能为负数");
        }
        validateUsageItems(dto.getProductionBox(), "纸箱生产");
        validateUsageItems(dto.getBoxUsage(), "纸箱使用");
        validateUsageItems(dto.getBoardUsage(), "纸板使用");
    }

    private void validateUsageItems(List<UsageItem> items, String label) {
        for (UsageItem item : safeItems(items)) {
            if (item == null) {
                throw new IllegalArgumentException(label + "明细不能为空");
            }
            if (defaultNumber(item.getQuantity()) < 0) {
                throw new IllegalArgumentException(label + "数量不能为负数");
            }
            if (defaultNumber(item.getQuantity()) > 0
                    && (item.getType() == null || item.getType().trim().isEmpty())) {
                throw new IllegalArgumentException(label + "类型不能为空");
            }
        }
    }

    private void normalizeRecord(RecordSubmitReqDTO dto) {
        dto.setClasses(dto.getClasses().trim());
        if (dto.getProductionBox() == null) {
            dto.setProductionBox(Collections.emptyList());
        }
        if (dto.getBoxUsage() == null) {
            dto.setBoxUsage(Collections.emptyList());
        }
        if (dto.getBoardUsage() == null) {
            dto.setBoardUsage(Collections.emptyList());
        }
    }

    private List<UsageItem> safeItems(List<UsageItem> items) {
        return items == null ? Collections.emptyList() : items;
    }

    private int sumItems(List<UsageItem> items) {
        int total = 0;
        for (UsageItem item : safeItems(items)) {
            total += defaultNumber(item == null ? null : item.getQuantity());
        }
        return total;
    }

    private int defaultNumber(Integer value) {
        return value == null ? 0 : value;
    }

    private String resolveCurrentClass(Long userId) {
        UserClassDTO classInfo = userOrgMapper.selectPrimaryClassByUserId(userId, "team");
        if (classInfo == null || classInfo.getOrgName() == null) {
            throw new IllegalArgumentException("当前用户未配置班组，请联系管理员");
        }
        return classInfo.getOrgName();
    }
}
