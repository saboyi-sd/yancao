package com.office.yancao.service;

import com.office.yancao.dto.PermissionCheckDTO;
import com.office.yancao.dto.PermissionCheckResultDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.UserScopeRole;
import com.office.yancao.entity.VerificationSegment;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserScopeRoleMapper;
import com.office.yancao.mapper.VerificationSegmentMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.untils.CurrentUserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * 岗位权限服务接口
 */
@Service
public class PositionService {

    @Autowired
    private VerificationSegmentMapper verificationSegmentMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private UserScopeRoleMapper userScopeRoleMapper;
    @Autowired
    private WorkOrderMapper workOrderMapper;
    /**
     * 检查用户岗位对当前线组的操作权限
     * @param permissionCheckDTO 权限检查请求参数
     * @return 权限检查结果
     */
    public PermissionCheckResultDTO checkPermission(PermissionCheckDTO permissionCheckDTO) {
        PermissionCheckResultDTO result = new PermissionCheckResultDTO();

        String positionName = normalizePositionName(permissionCheckDTO.getPosition());
        VerificationSegment segment = verificationSegmentMapper.selectByName(positionName);
        if (segment == null) {
            result.setAllow(false);
            result.setReason("未找到该岗位信息");
            return result;
        }
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.getUsersById(userId);
        List<UserScopeRole> roles = userScopeRoleMapper.selectActiveByUser(userId, LocalDate.now());
        boolean allowed = user != null && "ADMIN".equalsIgnoreCase(user.getRole());
        for (UserScopeRole role : roles) {
            if ("WORKSHOP_VERIFIER".equals(role.getRoleCode())) {
                allowed = true;
                break;
            }
            if ("SECTION_LEADER".equals(role.getRoleCode())
                    && "SECTION".equals(role.getScopeType())
                    && role.getScopeId().equals(segment.getSectionTypeId())) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            List<String> postNames = workOrderMapper.selectPostNamesByUserId(userId);
            for (String postName : postNames) {
                if (positionName.equals(normalizePositionName(postName))) {
                    allowed = true;
                    break;
                }
            }
        }
        result.setAllow(allowed);
        result.setPagePath(allowed ? segment.getPagePath() : null);
        result.setReason(allowed ? "" : "当前账号没有该岗位或工段的操作权限");
        return result;
    }

    private String normalizePositionName(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .replaceAll("(?i)(?:B/C|[ABC])$", "")
                .replace("片烟入库", "片烟出库")
                .replace("丝库工/跟班验证员", "丝库");
    }
}
