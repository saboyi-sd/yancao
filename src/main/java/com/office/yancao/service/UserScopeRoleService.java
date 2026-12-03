package com.office.yancao.service;

import com.office.yancao.dto.UserScopeRoleDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.UserScopeRole;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserScopeRoleMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserScopeRoleService {

    private final UserScopeRoleMapper userScopeRoleMapper;
    private final UserMapper userMapper;

    public List<UserScopeRole> list() {
        requireAdmin();
        return userScopeRoleMapper.selectAll();
    }

    public Map<String, Object> options() {
        requireAdmin();
        Map<String, Object> result = new HashMap<>();
        result.put("sections", userScopeRoleMapper.selectSectionOptions());
        result.put("teams", userScopeRoleMapper.selectTeamOptions());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public UserScopeRole save(UserScopeRoleDTO dto) {
        requireAdmin();
        UserScopeRole role = new UserScopeRole();
        role.setUserId(dto.getUserId());
        role.setRoleCode(dto.getRoleCode());
        role.setScopeType(dto.getScopeType());
        role.setScopeId(dto.getScopeId());
        role.setIsActive(Boolean.FALSE.equals(dto.getActive()) ? 0 : 1);
        role.setStartDate(dto.getStartDate());
        role.setEndDate(dto.getEndDate());
        userScopeRoleMapper.upsert(role);
        return role;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        requireAdmin();
        return userScopeRoleMapper.delete(id) > 0;
    }

    private void requireAdmin() {
        User user = userMapper.getUsersById(CurrentUserContext.requireUserId());
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(403, "仅管理员可以维护验证角色范围");
        }
    }
}
