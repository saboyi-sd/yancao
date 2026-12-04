package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.AttendanceLeaveApplyDTO;
import com.office.yancao.dto.AttendanceLeaveApproveDTO;
import com.office.yancao.dto.AttendanceLeaveDetailDTO;
import com.office.yancao.dto.AttendanceLeaveQueryDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.AttendanceLeaveApply;
import com.office.yancao.entity.AttendanceLeaveApprove;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.entity.admin.AttendanceEvent;
import com.office.yancao.entity.User;
import com.office.yancao.mapper.AttendanceLeaveApplyMapper;
import com.office.yancao.mapper.AttendanceLeaveApproveMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.admin.AttendanceDayMapper;
import com.office.yancao.mapper.admin.AttendanceEventMapper;
import com.office.yancao.mapper.admin.AttendanceAccessMapper;
import com.office.yancao.service.admin.AttendanceDomainConstants;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceLeaveService {

    private static final String APPLYING = "APPLYING";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";
    private static final String CANCELLED = "CANCELLED";
    private static final String PENDING = "PENDING";
    private static final String GROUP = "GROUP";
    private static final String DEPT = "DEPT";

    private final AttendanceLeaveApplyMapper applyMapper;
    private final AttendanceLeaveApproveMapper approveMapper;
    private final UserMapper userMapper;
    private final AttendanceAccessMapper attendanceAccessMapper;
    private final AttendanceDayMapper attendanceDayMapper;
    private final AttendanceEventMapper attendanceEventMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long submitApply(AttendanceLeaveApplyDTO dto) {
        ResolvedLeaveTime resolved = resolveLeaveTime(dto);
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.getUsersById(userId);
        if (user == null) {
            throw new BusinessException(401, "当前用户不存在或已停用");
        }

        Long teamId = attendanceAccessMapper.selectCurrentTeamIdForUser(userId);
        AttendanceTeamDTO team = teamId == null ? null : attendanceAccessMapper.selectTeamById(teamId);
        String groupName = team == null ? user.getClasses() : team.getTeamName();
        if (groupName == null || groupName.trim().isEmpty()) {
            throw new BusinessException(409, "当前用户未关联班组，不能提交请假");
        }

        if (applyMapper.countOverlapping(userId, dto.getStartTime(), dto.getEndTime()) > 0) {
            throw new BusinessException(409, "该时间段已存在待审批或已通过的请假");
        }

        AttendanceLeaveApply apply = new AttendanceLeaveApply();
        apply.setUserId(userId);
        apply.setUserName(user.getUsername());
        apply.setGroupName(groupName);
        apply.setLeaveShiftType(resolved.shiftType);
        apply.setLeaveType(dto.getLeaveType().trim());
        apply.setStartTime(resolved.startTime);
        apply.setEndTime(resolved.endTime);
        apply.setImages(trimToNull(dto.getImages()));
        apply.setRemark(trimToNull(dto.getRemark()));
        apply.setStatus(APPLYING);
        apply.setCreateTime(LocalDateTime.now());
        applyMapper.insert(apply);
        createApprovalFlow(apply.getId());
        return apply.getId();
    }

    public List<AttendanceLeaveApply> getMyApplications() {
        return applyMapper.selectByUserId(CurrentUserContext.requireUserId());
    }

    public AttendanceLeaveDetailDTO getApplyDetail(Long applyId) {
        AttendanceLeaveApply apply = requireApply(applyId);
        List<AttendanceLeaveApprove> approvals = approveMapper.findByApplyId(applyId);
        AttendanceLeaveApprove groupApproval = findApproval(approvals, GROUP);
        AttendanceLeaveApprove deptApproval = findApproval(approvals, DEPT);

        Long currentUserId = CurrentUserContext.requireUserId();
        boolean applicant = currentUserId.equals(apply.getUserId());
        boolean groupViewer = isGroupApprover(apply.getGroupName());
        boolean deptViewer = isDeptApprover();
        boolean canGroup = APPLYING.equals(apply.getStatus())
                && groupApproval != null
                && PENDING.equals(groupApproval.getApproveStatus())
                && groupViewer;
        boolean canDept = APPLYING.equals(apply.getStatus())
                && groupApproval != null
                && APPROVED.equals(groupApproval.getApproveStatus())
                && deptApproval != null
                && PENDING.equals(deptApproval.getApproveStatus())
                && deptViewer;
        if (!applicant && !groupViewer && !deptViewer) {
            throw new BusinessException(403, "无权查看该请假申请");
        }

        AttendanceLeaveDetailDTO detail = new AttendanceLeaveDetailDTO();
        detail.setApply(apply);
        detail.setApprovals(approvals);
        detail.setCanGroupApprove(canGroup);
        detail.setCanDeptApprove(canDept);
        detail.setImageUrls(splitImages(apply.getImages()));
        return detail;
    }

    public List<AttendanceLeaveApply> getPendingGroupApprovals(String status) {
        validateApproveStatus(status);
        Long userId = CurrentUserContext.requireUserId();
        boolean admin = isAdmin(userId);
        List<String> teamNames = admin
                ? teamNames(attendanceAccessMapper.selectAllTeams())
                : groupApprovalTeamNames(userId);
        if (teamNames.isEmpty()) {
            throw new BusinessException(403, "当前账号没有班长请假审批权限");
        }

        Map<Long, AttendanceLeaveApply> result = new LinkedHashMap<>();
        for (String teamName : teamNames) {
            for (AttendanceLeaveApply apply :
                    applyMapper.selectPendingApprovalsByGroup(teamName, status, GROUP)) {
                result.put(apply.getId(), apply);
            }
        }
        return new ArrayList<>(result.values());
    }

    public List<AttendanceLeaveApply> getPendingDeptApprovals(String status) {
        validateApproveStatus(status);
        requireDeptApprover();
        return applyMapper.selectByStatus(status, DEPT);
    }

    @Transactional(rollbackFor = Exception.class)
    public void groupApprove(Long applyId, AttendanceLeaveApproveDTO dto) {
        AttendanceLeaveApply apply = requireApply(applyId);
        requireGroupApprover(apply.getGroupName());
        if (!APPLYING.equals(apply.getStatus())) {
            throw new BusinessException(409, "当前申请不在班长审批阶段");
        }
        AttendanceLeaveApprove approval = approveMapper.findByApplyIdAndRole(applyId, GROUP);
        if (approval == null || !PENDING.equals(approval.getApproveStatus())) {
            throw new BusinessException(409, "班长审批记录已处理");
        }

        updateApproval(approval, dto);
        apply.setStatus(APPROVED.equals(dto.getApproveStatus()) ? APPLYING : REJECTED);
        applyMapper.update(apply);
        if (APPROVED.equals(dto.getApproveStatus())) {
            syncApprovedLeaveToAttendance(apply);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deptApprove(Long applyId, AttendanceLeaveApproveDTO dto) {
        AttendanceLeaveApply apply = requireApply(applyId);
        requireDeptApprover();
        if (!APPLYING.equals(apply.getStatus())) {
            throw new BusinessException(409, "当前申请不在主任审批阶段");
        }
        AttendanceLeaveApprove groupApproval = approveMapper.findByApplyIdAndRole(applyId, GROUP);
        if (groupApproval == null || !APPROVED.equals(groupApproval.getApproveStatus())) {
            throw new BusinessException(409, "班长尚未审批通过");
        }
        AttendanceLeaveApprove deptApproval = approveMapper.findByApplyIdAndRole(applyId, DEPT);
        if (deptApproval == null || !PENDING.equals(deptApproval.getApproveStatus())) {
            throw new BusinessException(409, "主任审批记录已处理");
        }

        updateApproval(deptApproval, dto);
        apply.setStatus(dto.getApproveStatus());
        applyMapper.update(apply);
        if (REJECTED.equals(dto.getApproveStatus())) {
            undoLeaveAttendanceSync(apply);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelApply(Long applyId) {
        AttendanceLeaveApply apply = requireApply(applyId);
        if (!CurrentUserContext.requireUserId().equals(apply.getUserId())) {
            throw new BusinessException(403, "只能取消自己的请假申请");
        }
        if (!APPLYING.equals(apply.getStatus())) {
            throw new BusinessException(409, "当前状态不能取消");
        }
        AttendanceLeaveApprove groupApproval = approveMapper.findByApplyIdAndRole(applyId, GROUP);
        if (groupApproval == null || !PENDING.equals(groupApproval.getApproveStatus())) {
            throw new BusinessException(409, "班长已处理，不能取消申请");
        }
        apply.setStatus(CANCELLED);
        applyMapper.update(apply);
    }

    public PageInfo<AttendanceLeaveApply> getLeaveList(AttendanceLeaveQueryDTO queryDTO) {
        if (queryDTO == null) {
            queryDTO = new AttendanceLeaveQueryDTO();
        }
        Long userId = CurrentUserContext.requireUserId();
        if (isAdmin(userId) || isManagement(userId)) {
            queryDTO.setRole(DEPT);
            queryDTO.setGroupName(null);
            queryDTO.setApproveRole(DEPT);
        } else {
            List<AttendanceTeamDTO> teams = attendanceAccessMapper.selectManagedTeams(userId);
            if (teams.isEmpty()) {
                throw new BusinessException(403, "当前账号没有请假管理权限");
            }
            queryDTO.setRole(GROUP);
            queryDTO.setGroupName(teams.get(0).getTeamName());
            queryDTO.setApproveRole(GROUP);
        }
        int pageNum = queryDTO.getPageNum() == null ? 1 : queryDTO.getPageNum();
        int pageSize = queryDTO.getPageSize() == null ? 10 : queryDTO.getPageSize();
        PageHelper.startPage(pageNum, pageSize);
        PageInfo<AttendanceLeaveApply> pageInfo = new PageInfo<>(applyMapper.selectLeaveList(
                queryDTO.getStatus(),
                queryDTO.getLeaveType(),
                queryDTO.getUsername(),
                queryDTO.getRole(),
                queryDTO.getGroupName(),
                queryDTO.getApproveStatus(),
                queryDTO.getApproveRole()));
        for (AttendanceLeaveApply apply : pageInfo.getList()) {
            fillApprovalStatus(apply);
        }
        return pageInfo;
    }

    private void fillApprovalStatus(AttendanceLeaveApply apply) {
        for (AttendanceLeaveApprove approval : approveMapper.findByApplyId(apply.getId())) {
            if (GROUP.equals(approval.getApproveRole())) {
                apply.setGroupApproveStatus(approval.getApproveStatus());
            } else if (DEPT.equals(approval.getApproveRole())) {
                apply.setDeptApproveStatus(approval.getApproveStatus());
            }
        }
    }

    private void createApprovalFlow(Long applyId) {
        AttendanceLeaveApprove groupApproval = new AttendanceLeaveApprove();
        groupApproval.setApplyId(applyId);
        groupApproval.setApproveRole(GROUP);
        groupApproval.setApproveStatus(PENDING);
        approveMapper.insert(groupApproval);

        AttendanceLeaveApprove deptApproval = new AttendanceLeaveApprove();
        deptApproval.setApplyId(applyId);
        deptApproval.setApproveRole(DEPT);
        deptApproval.setApproveStatus(PENDING);
        approveMapper.insert(deptApproval);
    }

    private void updateApproval(AttendanceLeaveApprove approval, AttendanceLeaveApproveDTO dto) {
        approval.setApproveUser(CurrentUserContext.requireUserId());
        approval.setApproveOpinion(trimToNull(dto.getApproveOpinion()));
        approval.setApproveStatus(dto.getApproveStatus());
        approval.setApproveTime(LocalDateTime.now());
        approveMapper.update(approval);
    }

    private void syncApprovedLeaveToAttendance(AttendanceLeaveApply apply) {
        LocalDate date = apply.getStartTime().toLocalDate();
        LocalDate endDate = apply.getEndTime().toLocalDate();
        Long operatorId = CurrentUserContext.requireUserId();

        while (!date.isAfter(endDate)) {
            LocalDateTime segmentStart = later(
                    apply.getStartTime(), date.atStartOfDay());
            LocalDateTime segmentEnd = earlier(
                    apply.getEndTime(), date.plusDays(1).atStartOfDay());
            if (segmentEnd.isAfter(segmentStart)) {
                long minutes = Duration.between(segmentStart, segmentEnd).toMinutes();
                syncLeaveSegment(apply, date, segmentStart, segmentEnd, minutes, operatorId);
            }
            date = date.plusDays(1);
        }
    }

    private void syncLeaveSegment(AttendanceLeaveApply apply,
                                  LocalDate date,
                                  LocalDateTime startTime,
                                  LocalDateTime endTime,
                                  long minutes,
                                  Long operatorId) {
        Long teamId = attendanceAccessMapper.selectTeamIdForUser(apply.getUserId(), date);
        if (teamId == null) {
            teamId = attendanceAccessMapper.selectCurrentTeamIdForUser(apply.getUserId());
        }
        if (teamId == null) {
            log.warn("请假审批同步考勤失败，用户未关联班组，applyId={}, userId={}",
                    apply.getId(), apply.getUserId());
            return;
        }
        AttendanceTeamDTO team = attendanceAccessMapper.selectTeamById(teamId);
        if (team == null) {
            log.warn("请假审批同步考勤失败，班组不存在，applyId={}, teamId={}",
                    apply.getId(), teamId);
            return;
        }

        AttendanceDay attendanceDay =
                attendanceDayMapper.selectByUserAndDate(apply.getUserId(), date);
        String shiftType = apply.getLeaveShiftType();
        if (shiftType == null || shiftType.trim().isEmpty()) {
            shiftType = attendanceDay == null ? "DAY" : attendanceDay.getShiftType();
        }

        if (minutes >= 8 * 60) {
            if (attendanceDay != null && attendanceDay.getLeaveApplyId() != null
                    && !attendanceDay.getLeaveApplyId().equals(apply.getId())) {
                throw new BusinessException(409, "该日期已被其他请假申请同步");
            }
            if (attendanceDay == null) {
                attendanceDay = new AttendanceDay();
                attendanceDay.setUserId(apply.getUserId());
                attendanceDay.setUserName(apply.getUserName());
                attendanceDay.setTeamId(team.getTeamId());
                attendanceDay.setGroupName(team.getTeamName());
                attendanceDay.setAttendanceDate(date);
                attendanceDay.setShiftType(shiftType);
                attendanceDay.setCreateBy(operatorId);
            } else if (!apply.getId().equals(attendanceDay.getLeaveApplyId())) {
                attendanceDay.setPreviousWorkStatus(attendanceDay.getWorkStatus());
                attendanceDay.setPreviousAttendanceDays(attendanceDay.getAttendanceDays());
                attendanceDay.setPreviousRemark(attendanceDay.getRemark());
            }
            attendanceDay.setLeaveApplyId(apply.getId());
            attendanceDay.setWorkStatus(AttendanceDomainConstants.STATUS_LEAVE);
            attendanceDay.setAttendanceDays(BigDecimal.ZERO.setScale(2));
            if (attendanceDay.getRemark() == null || attendanceDay.getRemark().trim().isEmpty()) {
                attendanceDay.setRemark(apply.getRemark());
            }
            attendanceDay.setUpdatedBy(operatorId);
            attendanceDayMapper.upsert(attendanceDay);
            return;
        }

        if (attendanceEventMapper.countVacationEventByLeaveId(apply.getId(), date) > 0) {
            return;
        }
        AttendanceEvent event = new AttendanceEvent();
        event.setAttendanceDayId(attendanceDay == null ? null : attendanceDay.getId());
        event.setLeaveApplyId(apply.getId());
        event.setUserId(apply.getUserId());
        event.setUserName(apply.getUserName());
        event.setTeamId(team.getTeamId());
        event.setGroupName(team.getTeamName());
        event.setAttendanceDate(date);
        event.setShiftType(shiftType);
        event.setEventType(AttendanceDomainConstants.EVENT_VACATION);
        event.setStartTime(startTime);
        event.setEndTime(endTime);
        event.setDurationHours(BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP));
        event.setRemark(apply.getRemark());
        event.setCreateBy(operatorId);
        event.setUpdatedBy(operatorId);
        event.setVoidFlag(0);
        attendanceEventMapper.insert(event);
    }

    private void undoLeaveAttendanceSync(AttendanceLeaveApply apply) {
        Long operatorId = CurrentUserContext.requireUserId();
        for (AttendanceDay attendanceDay :
                attendanceDayMapper.selectByLeaveApplyId(apply.getId())) {
            if (attendanceDay.getPreviousWorkStatus() == null) {
                attendanceDayMapper.deleteById(attendanceDay.getId());
                continue;
            }
            attendanceDay.setWorkStatus(attendanceDay.getPreviousWorkStatus());
            attendanceDay.setAttendanceDays(attendanceDay.getPreviousAttendanceDays());
            attendanceDay.setRemark(attendanceDay.getPreviousRemark());
            attendanceDay.setLeaveApplyId(null);
            attendanceDay.setPreviousWorkStatus(null);
            attendanceDay.setPreviousAttendanceDays(null);
            attendanceDay.setPreviousRemark(null);
            attendanceDay.setUpdatedBy(operatorId);
            attendanceDayMapper.upsert(attendanceDay);
        }
        attendanceEventMapper.deleteByLeaveApplyId(apply.getId());
    }

    private LocalDateTime later(LocalDateTime left, LocalDateTime right) {
        return left.isAfter(right) ? left : right;
    }

    private LocalDateTime earlier(LocalDateTime left, LocalDateTime right) {
        return left.isBefore(right) ? left : right;
    }

    private AttendanceLeaveApply requireApply(Long applyId) {
        AttendanceLeaveApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException(404, "请假申请不存在");
        }
        return apply;
    }

    private AttendanceLeaveApprove findApproval(List<AttendanceLeaveApprove> approvals, String role) {
        for (AttendanceLeaveApprove approval : approvals) {
            if (role.equals(approval.getApproveRole())) {
                return approval;
            }
        }
        return null;
    }

    private ResolvedLeaveTime resolveLeaveTime(AttendanceLeaveApplyDTO dto) {
        ResolvedLeaveTime resolved = new ResolvedLeaveTime();
        if (dto.getStartDate() != null || dto.getEndDate() != null
                || dto.getLeaveShiftType() != null) {
            if (dto.getStartDate() == null || dto.getEndDate() == null) {
                throw new BusinessException(400, "请选择请假开始和结束日期");
            }
            if (dto.getEndDate().isBefore(dto.getStartDate())) {
                throw new BusinessException(400, "请假结束日期不能早于开始日期");
            }
            String shiftType = dto.getLeaveShiftType();
            if (shiftType == null || !AttendanceDomainConstants.SHIFT_TYPES.contains(shiftType)) {
                throw new BusinessException(400, "请假班次不合法");
            }
            resolved.shiftType = shiftType;
            if (AttendanceDomainConstants.SHIFT_DAY.equals(shiftType)) {
                resolved.startTime = dto.getStartDate().atTime(8, 0);
                resolved.endTime = dto.getEndDate().atTime(16, 0);
            } else if (AttendanceDomainConstants.SHIFT_MID.equals(shiftType)) {
                resolved.startTime = dto.getStartDate().atTime(16, 0);
                resolved.endTime = dto.getEndDate().plusDays(1).atStartOfDay();
            } else {
                resolved.startTime = dto.getStartDate().atStartOfDay();
                resolved.endTime = dto.getEndDate().atTime(8, 0);
            }
        } else {
            if (dto.getStartTime() == null || dto.getEndTime() == null) {
                throw new BusinessException(400, "请选择请假日期和班次");
            }
            resolved.startTime = dto.getStartTime();
            resolved.endTime = dto.getEndTime();
            resolved.shiftType = dto.getLeaveShiftType() == null ? "DAY" : dto.getLeaveShiftType();
        }
        if (!resolved.endTime.isAfter(resolved.startTime)) {
            throw new BusinessException(400, "结束时间必须晚于开始时间");
        }
        if (Duration.between(resolved.startTime, resolved.endTime).toMinutes() > 31L * 24 * 60) {
            throw new BusinessException(400, "单次请假不能超过31天");
        }
        return resolved;
    }

    private void validateApproveStatus(String status) {
        if (!Arrays.asList(PENDING, APPROVED, REJECTED).contains(status)) {
            throw new BusinessException(400, "审批状态不合法");
        }
    }

    private void requireGroupApprover(String groupName) {
        Long userId = CurrentUserContext.requireUserId();
        if (isAdmin(userId)) {
            return;
        }
        if (groupApprovalTeamNames(userId).contains(groupName)) {
            return;
        }
        throw new BusinessException(403, "只能审批本班组的请假申请");
    }

    private boolean isGroupApprover(String groupName) {
        Long userId = CurrentUserContext.requireUserId();
        if (isAdmin(userId)) {
            return true;
        }
        return groupApprovalTeamNames(userId).contains(groupName);
    }

    private List<String> groupApprovalTeamNames(Long userId) {
        List<String> names = teamNames(attendanceAccessMapper.selectManagedTeams(userId));
        if (!names.isEmpty()) {
            return names;
        }
        User user = userMapper.getUsersById(userId);
        if (user != null
                && Arrays.asList("班长", "副班长").contains(user.getClassRole())
                && user.getClasses() != null
                && !user.getClasses().trim().isEmpty()) {
            names.add(user.getClasses().trim());
        }
        return names;
    }

    private List<String> teamNames(List<AttendanceTeamDTO> teams) {
        List<String> names = new ArrayList<>();
        for (AttendanceTeamDTO team : teams) {
            if (team.getTeamName() != null && !team.getTeamName().trim().isEmpty()) {
                names.add(team.getTeamName());
            }
        }
        return names;
    }

    private void requireDeptApprover() {
        Long userId = CurrentUserContext.requireUserId();
        if (!isAdmin(userId) && !isManagement(userId)) {
            throw new BusinessException(403, "当前账号没有车间请假审批权限");
        }
    }

    private boolean isDeptApprover() {
        Long userId = CurrentUserContext.requireUserId();
        return isAdmin(userId) || isManagement(userId);
    }

    private boolean isAdmin(Long userId) {
        return AttendanceDomainConstants.ROLE_ADMIN.equalsIgnoreCase(
                attendanceAccessMapper.selectSystemRole(userId));
    }

    private boolean isManagement(Long userId) {
        return attendanceAccessMapper.countManagementRole(userId) > 0;
    }

    private List<String> splitImages(String images) {
        List<String> result = new ArrayList<>();
        if (images == null || images.trim().isEmpty()) {
            return result;
        }
        for (String image : images.split(",")) {
            if (!image.trim().isEmpty()) {
                result.add(image.trim());
            }
        }
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static class ResolvedLeaveTime {
        private String shiftType;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
    }
}
