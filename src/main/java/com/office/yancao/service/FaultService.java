package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.FaultReportDTO;
import com.office.yancao.dto.FaultRespList;
import com.office.yancao.dto.FaultUpDto;
import com.office.yancao.entity.FaultImage;
import com.office.yancao.entity.FaultReport;
import com.office.yancao.entity.User;
import com.office.yancao.mapper.FaultImageMapper;
import com.office.yancao.mapper.FaultReportMapper;
import com.office.yancao.mapper.PositionLineRuleMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class FaultService {

    private static final String TYPE_PRODUCE = "produce";
    private static final String TYPE_ELECTRICAL = "electrical";
    private static final String TYPE_MECHANICAL = "mechanical";

    private final FaultReportMapper faultReportMapper;
    private final FaultImageMapper faultImageMapper;
    private final PositionLineRuleMapper positionLineRuleMapper;
    private final UserMapper userMapper;

    public FaultService(FaultReportMapper faultReportMapper,
                        FaultImageMapper faultImageMapper,
                        PositionLineRuleMapper positionLineRuleMapper,
                        UserMapper userMapper) {
        this.faultReportMapper = faultReportMapper;
        this.faultImageMapper = faultImageMapper;
        this.positionLineRuleMapper = positionLineRuleMapper;
        this.userMapper = userMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createFaultReport(FaultReportDTO dto) {
        User currentUser = requireCurrentUser();
        String type = normalizeReportType(dto.getType());
        String description = trimToNull(dto.getDescription());
        if (description == null) {
            throw new BusinessException(400, "异常描述不能为空");
        }
        if (description.length() > 255) {
            throw new BusinessException(400, "异常描述不能超过255个字符");
        }
        String line = normalizeLine(firstNonBlank(dto.getLine(), currentUser.getLine()));
        if (line == null) {
            throw new BusinessException(400, "请选择线别");
        }

        FaultReport fault = new FaultReport();
        fault.setReporterId(currentUser.getId());
        fault.setLine(line);
        fault.setSection(firstNonBlank(dto.getSection(), currentUser.getPosition()));
        fault.setType(type);
        fault.setDescription(description);
        fault.setStatus("reported");
        fault.setReportTime(LocalDateTime.now());
        fault.setCreatedTime(LocalDateTime.now());
        faultReportMapper.insert(fault);

        saveImages(fault.getId(), dto.getImageUrls(), "initial");
        return fault.getId();
    }

    public List<String> getLineOptions() {
        return positionLineRuleMapper.selectDistinctAllowedLines();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean markAsArrived(FaultUpDto faultUpDto) {
        User currentUser = requireCurrentUser();
        FaultReport fault = requireFault(faultUpDto.getFaultId());
        String targetStatus = trimToNull(faultUpDto.getStatus());

        if (isQualityFault(fault)) {
            throw new BusinessException(400, "质量异常请通过质量异常处理接口操作");
        }
        if (!canHandleEquipment(currentUser, fault)) {
            throw new BusinessException(403, "无权处理该设备异常");
        }

        int updated;
        if ("acknowledged".equals(targetStatus)) {
            requireStatus(fault, "reported");
            updated = faultReportMapper.updateToGet(fault.getId(), targetStatus, currentUser.getId());
        } else if ("progress".equals(targetStatus)) {
            requireStatus(fault, "acknowledged");
            requireAssignedOrUnassigned(currentUser, fault);
            updated = faultReportMapper.updateToArrived(fault.getId(), targetStatus);
        } else if ("repaired".equals(targetStatus)) {
            requireStatus(fault, "progress");
            requireAssignedOrUnassigned(currentUser, fault);
            if (fault.getArrivalTime() == null) {
                throw new BusinessException(409, "缺少开始维修时间，无法计算处理时长");
            }
            long durationMinutes = Math.max(
                    0L,
                    Duration.between(fault.getArrivalTime(), LocalDateTime.now()).toMinutes()
            );
            updated = faultReportMapper.updateToRepaired(
                    fault.getId(),
                    targetStatus,
                    durationMinutes,
                    trimToNull(faultUpDto.getRepairNotes()),
                    currentUser.getId()
            );
        } else {
            throw new BusinessException(400, "不支持的设备异常目标状态");
        }

        requireUpdated(updated);
        if (!"acknowledged".equals(targetStatus)) {
            saveImages(fault.getId(), faultUpDto.getImages(), targetStatus);
        }
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean markAdminArrived(FaultUpDto faultUpDto) {
        User currentUser = requireCurrentUser();
        FaultReport fault = requireFault(faultUpDto.getFaultId());
        String targetStatus = trimToNull(faultUpDto.getStatus());

        if (!isQualityFault(fault)) {
            throw new BusinessException(400, "设备异常请通过设备维修接口操作");
        }
        if (!isAdmin(currentUser)) {
            if (!isTeamLeader(currentUser)) {
                throw new BusinessException(403, "仅本班班长或管理员可以处理质量异常");
            }
            requireSameTeam(currentUser, fault);
        }

        int updated;
        if ("progress".equals(targetStatus)) {
            requireStatus(fault, "reported");
            updated = faultReportMapper.updateToGet(fault.getId(), targetStatus, currentUser.getId());
        } else if ("repaired".equals(targetStatus)) {
            requireStatus(fault, "progress");
            if (fault.getQueryTime() == null) {
                throw new BusinessException(409, "缺少异常接收时间，无法计算处理时长");
            }
            long durationMinutes = Math.max(
                    0L,
                    Duration.between(fault.getQueryTime(), LocalDateTime.now()).toMinutes()
            );
            updated = faultReportMapper.updateToRepaired(
                    fault.getId(),
                    targetStatus,
                    durationMinutes,
                    trimToNull(faultUpDto.getRepairNotes()),
                    currentUser.getId()
            );
        } else {
            throw new BusinessException(400, "不支持的质量异常目标状态");
        }

        requireUpdated(updated);
        saveImages(fault.getId(), faultUpDto.getProcessImageUrls(), "progress");
        saveImages(fault.getId(), faultUpDto.getResultImageUrls(), "repaired");
        return true;
    }

    public FaultReportDTO getFaultDetail(Long id) {
        User currentUser = requireCurrentUser();
        FaultReport fault = requireFault(id);
        requireCanView(currentUser, fault);

        FaultReportDTO dto = new FaultReportDTO();
        dto.setId(fault.getId());
        dto.setLine(fault.getLine());
        dto.setReporterId(fault.getReporterId());
        dto.setSection(fault.getSection());
        dto.setType(fault.getType());
        dto.setDescription(fault.getDescription());
        dto.setStatus(fault.getStatus());
        dto.setReportTime(fault.getReportTime());
        dto.setArrivalTime(fault.getArrivalTime());
        dto.setRepairTime(fault.getRepairTime());
        dto.setRepairmanId(fault.getRepairmanId());
        dto.setDurationMinutes(fault.getDurationMinutes());
        dto.setRepairNotes(fault.getRepairNotes());
        User reporter = findUser(fault.getReporterId());
        dto.setReporterName(reporter == null ? "未知用户" : reporter.getUsername());
        dto.setReporterClassId(reporter == null ? null : reporter.getClassId());
        dto.setRepairmanName(resolveUserName(fault.getRepairmanId(), null));

        dto.setImageUrls(faultImageMapper.findByFaultIdAndType(id, "initial"));
        dto.setArrivalImageUrls(faultImageMapper.findByFaultIdAndType(id, "progress"));
        dto.setRepairImageUrls(faultImageMapper.findByFaultIdAndType(id, "repaired"));
        return dto;
    }

    public PageInfo<FaultRespList> faultListByType(String faultType, Integer pageNum, Integer pageSize) {
        User currentUser = requireCurrentUser();
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);

        boolean viewElectrical = isElectrician(currentUser);
        boolean viewMechanical = isMechanic(currentUser);
        boolean viewAll = isAdmin(currentUser);
        Long viewTeamId = isTeamLeader(currentUser) ? currentUser.getClassId() : null;

        PageHelper.startPage(safePageNum, safePageSize);
        List<FaultRespList> reports = faultReportMapper.selectVisibleFaults(
                normalizeFaultTypeFilter(faultType),
                currentUser.getId(),
                viewAll,
                viewTeamId,
                viewElectrical,
                viewMechanical
        );
        return new PageInfo<>(reports);
    }

    private void requireCanView(User currentUser, FaultReport fault) {
        if (isAdmin(currentUser)) {
            return;
        }
        if (isTeamLeader(currentUser) && isSameTeam(currentUser, fault)) {
            return;
        }
        if (currentUser.getId() != null && currentUser.getId().equals(fault.getReporterId())) {
            return;
        }
        if (!isQualityFault(fault) && canHandleEquipment(currentUser, fault)) {
            return;
        }
        throw new BusinessException(403, "无权查看该异常");
    }

    private boolean canHandleEquipment(User user, FaultReport fault) {
        if (isAdmin(user)) {
            return true;
        }
        String type = fault.getType() == null ? "" : fault.getType();
        return (isElectrician(user) && type.contains(TYPE_ELECTRICAL))
                || (isMechanic(user) && type.contains(TYPE_MECHANICAL));
    }

    private void requireAssignedOrUnassigned(User currentUser, FaultReport fault) {
        if (isAdmin(currentUser) || fault.getRepairmanId() == null
                || currentUser.getId().equals(fault.getRepairmanId())) {
            return;
        }
        throw new BusinessException(403, "该异常已由其他人员接收");
    }

    private void requireSameTeam(User currentUser, FaultReport fault) {
        if (!isSameTeam(currentUser, fault)) {
            throw new BusinessException(403, "仅本班班长可以处理该异常");
        }
    }

    private boolean isSameTeam(User currentUser, FaultReport fault) {
        if (currentUser.getClassId() == null || fault.getReporterId() == null) {
            return false;
        }
        User reporter = findUser(fault.getReporterId());
        return reporter != null && currentUser.getClassId().equals(reporter.getClassId());
    }

    private boolean isAdmin(User user) {
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    private boolean isTeamLeader(User user) {
        return containsText(user.getClassRole(), "班长")
                || containsText(user.getGroupRole(), "班长");
    }

    private boolean isElectrician(User user) {
        return containsAny(user.getRole(), "electrical", "电工")
                || containsAny(user.getClasses(), "电工班", "电气组", "电修班")
                || containsAny(user.getGroupRole(), "电器管理员", "电气管理员")
                || containsAny(user.getPosition(), "电工", "电气维修", "电修");
    }

    private boolean isMechanic(User user) {
        return containsAny(user.getRole(), "mechanical", "机修", "维修")
                || containsAny(user.getClasses(), "维修班", "维修组", "机修班", "机修组")
                || containsText(user.getGroupRole(), "机械管理员")
                || containsAny(user.getPosition(), "机修工", "维修工", "修理工", "机械维修");
    }

    private boolean isQualityFault(FaultReport fault) {
        String type = fault.getType();
        return TYPE_PRODUCE.equals(type) || "quality".equals(type) || "production".equals(type);
    }

    private User requireCurrentUser() {
        Long userId = CurrentUserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        User user = userMapper.getUsersById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在");
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new BusinessException(403, "当前用户不可用");
        }
        return user;
    }

    private FaultReport requireFault(Long id) {
        if (id == null) {
            throw new BusinessException(400, "异常ID不能为空");
        }
        FaultReport fault = faultReportMapper.findById(id);
        if (fault == null) {
            throw new BusinessException(404, "异常记录不存在");
        }
        return fault;
    }

    private void requireStatus(FaultReport fault, String expectedStatus) {
        if (!expectedStatus.equals(fault.getStatus())) {
            throw new BusinessException(409, "异常状态已变化，请刷新后重试");
        }
    }

    private void requireUpdated(int updated) {
        if (updated <= 0) {
            throw new BusinessException(409, "异常状态已变化，请刷新后重试");
        }
    }

    private void saveImages(Long faultId, List<String> imageUrls, String imageType) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return;
        }
        if (imageUrls.size() > 3) {
            throw new BusinessException(400, "单个处理阶段最多上传3张图片");
        }
        for (String imageUrl : imageUrls) {
            String normalizedUrl = trimToNull(imageUrl);
            if (normalizedUrl == null) {
                continue;
            }
            FaultImage faultImage = new FaultImage();
            faultImage.setFaultId(faultId);
            faultImage.setImageUrl(normalizedUrl);
            faultImage.setImageType(imageType);
            faultImageMapper.insert(faultImage);
        }
    }

    private String normalizeReportType(String value) {
        String normalized = trimToNull(value);
        if (normalized == null) {
            throw new BusinessException(400, "异常类型不能为空");
        }
        normalized = normalized.toLowerCase();
        if ("produce".equals(normalized) || "quality".equals(normalized)
                || "production".equals(normalized)) {
            return TYPE_PRODUCE;
        }

        Set<String> types = new LinkedHashSet<>();
        for (String item : normalized.split(",")) {
            String type = item.trim();
            if (TYPE_ELECTRICAL.equals(type) || TYPE_MECHANICAL.equals(type)) {
                types.add(type);
            } else if (!type.isEmpty()) {
                throw new BusinessException(400, "不支持的设备维修类型");
            }
        }
        if (types.isEmpty()) {
            throw new BusinessException(400, "请选择设备维修类型");
        }
        return String.join(",", types);
    }

    private String normalizeFaultTypeFilter(String value) {
        String normalized = trimToNull(value);
        if (normalized == null || "all".equalsIgnoreCase(normalized)) {
            return "";
        }
        normalized = normalized.toLowerCase();
        if (TYPE_ELECTRICAL.equals(normalized) || TYPE_MECHANICAL.equals(normalized)) {
            return normalized;
        }
        if ("quality".equals(normalized) || "production".equals(normalized)) {
            return TYPE_PRODUCE;
        }
        return normalized;
    }

    private String resolveUserName(Long userId, String fallback) {
        User user = findUser(userId);
        return user == null ? fallback : user.getUsername();
    }

    private User findUser(Long userId) {
        return userId == null ? null : userMapper.getUsersById(userId);
    }

    private String firstNonBlank(String first, String second) {
        String value = trimToNull(first);
        return value == null ? trimToNull(second) : value;
    }

    private String normalizeLine(String value) {
        String line = trimToNull(value);
        if (line == null) {
            return null;
        }
        String normalized = line.endsWith("线") ? line.substring(0, line.length() - 1).trim() : line;
        return normalized.isEmpty() ? null : normalized;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean containsText(String value, String text) {
        return value != null && value.contains(text);
    }

    private boolean containsAny(String value, String... texts) {
        if (value == null) {
            return false;
        }
        for (String text : texts) {
            if (value.contains(text)) {
                return true;
            }
        }
        return false;
    }
}
