package com.office.yancao.service;

import com.office.yancao.dto.LoginDTO;
import com.office.yancao.dto.OrgOptionDTO;
import com.office.yancao.dto.OrgRoleOptionDTO;
import com.office.yancao.dto.PostOptionDTO;
import com.office.yancao.dto.RegisterDTO;
import com.office.yancao.dto.UserCreateDTO;
import com.office.yancao.dto.UserUpdateDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.UserInfo;
import com.office.yancao.mapper.UserInfoMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.mapper.UserOrgMapper;
import com.office.yancao.mapper.UserProfileMapper;
import com.office.yancao.mapper.UserScopeRoleMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import com.office.yancao.untils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserInfoMapper userInfoMapper;
    private final UserOrgMapper userOrgMapper;
    private final UserProfileMapper userProfileMapper;
    private final UserScopeRoleMapper userScopeRoleMapper;
    private final JwtUtil jwtUtil;
    private final PasswordService passwordService;

    public Map<String, Object> findByUsername(LoginDTO loginDTO) {
        Map<String, Object> result = new HashMap<>();
        User dbUser;
        if (!isBlank(loginDTO.getAccount())) {
            dbUser = userMapper.getUserByAccount(loginDTO.getAccount().trim());
        } else if (loginDTO.getUserId() > 0) {
            // 兼容尚未升级的旧客户端。
            dbUser = userMapper.getUsersById(loginDTO.getUserId());
        } else {
            dbUser = null;
        }
        if (dbUser == null || !Integer.valueOf(1).equals(dbUser.getStatus())) {
            result.put("code", "401");
            result.put("msg", "用户不存在或已停用");
            return result;
        }
        if (!passwordService.matches(loginDTO.getPassword(), dbUser.getPassword())) {
            result.put("code", "401");
            result.put("msg", "密码错误");
            return result;
        }

        String token = jwtUtil.generateToken(dbUser.getId().toString());
        Map<String, Object> userInfo = buildLoginUserInfo(dbUser);
        userInfo.put("approvalRoles",
                userScopeRoleMapper.selectActiveByUser(dbUser.getId(), LocalDate.now()));

        result.put("code", "200");
        result.put("msg", "登录成功");
        result.put("token", token);
        result.put("userId", dbUser.getId());
        result.put("user", userInfo);
        result.put("userInfo", userInfo);
        return result;
    }

    public Map<String, Object> getCurrentUserInfo() {
        Long userId = CurrentUserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        User user = userMapper.getUsersById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在");
        }
        Map<String, Object> userInfo = buildLoginUserInfo(user);
        userInfo.put("approvalRoles", userScopeRoleMapper.selectActiveByUser(userId, LocalDate.now()));
        return userInfo;
    }

    private Map<String, Object> buildLoginUserInfo(User user) {
        Map<String, Object> userInfo = new HashMap<>();
        String managerName = resolveManagerName(user.getClassRole(), user.getGroupRole());

        userInfo.put("id", user.getId());
        userInfo.put("userId", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("name", user.getUsername());
        userInfo.put("role", user.getRole());
        userInfo.put("phone", user.getPhone());
        userInfo.put("department", user.getDepartment());

        userInfo.put("classId", user.getClassId());
        userInfo.put("class", user.getClasses());
        userInfo.put("classes", user.getClasses());
        userInfo.put("className", user.getClasses());
        userInfo.put("classRole", user.getClassRole());
        userInfo.put("groupId", user.getGroupId());
        userInfo.put("groupName", user.getGroupName());
        userInfo.put("groupRole", user.getGroupRole());
        userInfo.put("partyId", user.getPartyId());
        userInfo.put("party", user.getParty());
        userInfo.put("partyName", user.getParty());
        userInfo.put("partyRole", user.getPartyRole());

        userInfo.put("section", user.getSection());
        userInfo.put("line", user.getLine());
        userInfo.put("position", user.getPosition());
        userInfo.put("support_position", user.getSupportPosition());
        userInfo.put("supportPosition", user.getSupportPosition());
        userInfo.put("mangerName", managerName);
        userInfo.put("member", "");
        return userInfo;
    }

    private String resolveManagerName(String classRole, String groupRole) {
        if (classRole != null && !classRole.trim().isEmpty() && !"成员".equals(classRole)) {
            return classRole;
        }
        if (groupRole != null && !groupRole.trim().isEmpty()) {
            return groupRole;
        }
        return classRole == null ? "成员" : classRole;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(RegisterDTO registerDTO) {
        Map<String, Object> result = new HashMap<>();
        if (isBlank(registerDTO.getUsername()) || isBlank(registerDTO.getPassword())) {
            result.put("code", 400);
            result.put("msg", "姓名和密码不能为空");
            return result;
        }
        if (isBlank(registerDTO.getEmployeeId())) {
            result.put("code", 400);
            result.put("msg", "工号不能为空");
            return result;
        }
        if (userInfoMapper.existsByEmployeeId(registerDTO.getEmployeeId().trim())) {
            result.put("code", 400);
            result.put("msg", "工号已存在");
            return result;
        }
        if (!isBlank(registerDTO.getPhone())
                && userInfoMapper.existsByPhone(registerDTO.getPhone().trim())) {
            result.put("code", 400);
            result.put("msg", "手机号已被使用");
            return result;
        }
        if (userInfoMapper.selectByUsername(registerDTO.getUsername()) != null) {
            result.put("code", 400);
            result.put("msg", "用户名已存在");
            return result;
        }
        if (isBlank(registerDTO.getClasses())) {
            result.put("code", 400);
            result.put("msg", "班组不能为空");
            return result;
        }

        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(registerDTO.getUsername());
        userInfo.setEmployeeId(registerDTO.getEmployeeId().trim());
        userInfo.setPhone(isBlank(registerDTO.getPhone()) ? null : registerDTO.getPhone().trim());
        userInfo.setPassword(passwordService.encode(registerDTO.getPassword()));
        userInfo.setRole(normalizeSystemRole(registerDTO.getRole()));
        userInfo.setBirthday(registerDTO.getBirthday() == null ? null : Date.valueOf(registerDTO.getBirthday()));
        userInfo.setStatus(1);
        userInfoMapper.insertUserInfo(userInfo);

        Long userId = userInfo.getId();
        writeRegisterOrgs(userId, registerDTO.getClasses(), registerDTO.getParty(), registerDTO.getMember());
        insertWorkshopRelation(userId);
        writeRegisterPost(userId, registerDTO);

        result.put("code", 200);
        result.put("msg", "注册成功");
        result.put("userId", userId);
        return result;
    }

    private void writeRegisterPost(Long userId, RegisterDTO dto) {
        if (isBlank(dto.getPosition()) || "-".equals(dto.getPosition())) {
            return;
        }
        Long teamId = resolveTeamOrgId(dto.getClasses());
        if (teamId == null) {
            return;
        }
        String firstSection = firstValue(dto.getSection());
        Long sectionId = firstSection == null ? null
                : userOrgMapper.selectSectionIdByNameAndParent(normalizeSectionName(firstSection), teamId);
        if (sectionId == null) {
            return;
        }

        Long postId = ensurePost(dto.getPosition(), sectionId);
        userProfileMapper.insertUserPost(userId, postId, "PRIMARY", resolveLine(postId, dto.getLine()));
        if (!isBlank(dto.getSupport_position()) && !"-".equals(dto.getSupport_position())) {
            for (String supportName : dto.getSupport_position().split(",")) {
                String normalized = supportName.trim();
                if (normalized.isEmpty() || normalized.equals(dto.getPosition())) {
                    continue;
                }
                Long supportId = ensurePost(normalized, sectionId);
                String supportRequested = dto.getLine();
                userProfileMapper.insertUserPost(
                        userId, supportId, "SUPPORT", resolveLine(supportId, supportRequested));
            }
        }
    }

    private Long ensurePost(String postName, Long sectionId) {
        Long postId = userProfileMapper.selectPostIdByNameAndSection(postName, sectionId);
        if (postId == null) {
            userProfileMapper.insertPost(postName, sectionId, inferLineScope(postName));
            postId = userProfileMapper.selectPostIdByNameAndSection(postName, sectionId);
        }
        return postId;
    }

    public List<User> listUsers() {
        return userMapper.listUsers();
    }

    public boolean canManageUser(Long managerId, Long targetUserId) {
        return userMapper.canManageUser(managerId, targetUserId);
    }

    public boolean canCreateUser(Long managerId) {
        return userMapper.canCreateUser(managerId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long addUser(UserCreateDTO dto) {
        validateUserCreate(dto);

        UserInfo userInfo = new UserInfo();
        userInfo.setUsername(dto.getUsername());
        userInfo.setEmployeeId(dto.getEmployeeId().trim());
        userInfo.setPhone(isBlank(dto.getPhone()) ? null : dto.getPhone().trim());
        userInfo.setPassword(passwordService.encode(dto.getPassword()));
        userInfo.setRole("USER");
        userInfo.setBirthday(dto.getBirthday() == null ? null : Date.valueOf(dto.getBirthday()));
        userInfo.setStatus(1);
        userInfoMapper.insertUserInfo(userInfo);

        Long userId = userInfo.getId();
        writeUserOrgs(userId, dto.getGroupId(), dto.getClassId(), dto.getSectionId(), dto.getPartyId(),
                dto.getGroupRole(), dto.getClassRole(), dto.getPartyRole(),
                dto.getPartyGroupId(), dto.getPartyGroupRole());
        insertWorkshopRelation(userId);
        insertUserPostIfPresent(userId, dto);
        return userId;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateUser(UserUpdateDTO dto) {
        if (dto.getId() == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (userInfoMapper.selectById(dto.getId()) == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        if (!isBlank(dto.getPassword()) && dto.getPassword().length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于6位");
        }
        validateUserOrganization(dto);

        userInfoMapper.updateUserInfo(dto);
        userOrgMapper.deleteByUserId(dto.getId());
        userProfileMapper.deleteUserPosts(dto.getId());

        writeUserOrgs(dto.getId(), dto.getGroupId(), dto.getClassId(), dto.getSectionId(), dto.getPartyId(),
                dto.getGroupRole(), dto.getClassRole(), dto.getPartyRole(),
                dto.getPartyGroupId(), dto.getPartyGroupRole());
        insertWorkshopRelation(dto.getId());
        insertUserPostIfPresent(dto.getId(), dto);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteUsers(List<Long> userIds, Long managerId) {
        if (managerId == null) {
            throw new BusinessException(401, "登录状态已失效");
        }
        if (userIds == null || userIds.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的用户");
        }

        Set<Long> targetIds = new LinkedHashSet<>();
        for (Long userId : userIds) {
            if (userId != null) {
                targetIds.add(userId);
            }
        }
        if (targetIds.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的用户");
        }
        if (targetIds.size() > 100) {
            throw new IllegalArgumentException("单次最多删除100个用户");
        }
        if (targetIds.contains(managerId)) {
            throw new IllegalArgumentException("不能删除当前登录账号");
        }

        int deletedCount = 0;
        for (Long targetId : targetIds) {
            UserInfo target = userInfoMapper.selectById(targetId);
            if (target == null) {
                throw new IllegalArgumentException("用户不存在或已删除");
            }
            if (Integer.valueOf(0).equals(target.getStatus())) {
                continue;
            }
            if (!userMapper.canManageUser(managerId, targetId)) {
                throw new BusinessException(403, "没有权限删除用户：" + target.getUsername());
            }

            userInfoMapper.deactivateById(targetId);
            userOrgMapper.deactivateByUserId(targetId);
            userProfileMapper.deactivateUserPosts(targetId);
            userScopeRoleMapper.deactivateByUserId(targetId);
            deletedCount++;
        }
        return deletedCount;
    }

    private void validateUserCreate(UserCreateDTO dto) {
        if (dto == null || isBlank(dto.getUsername())) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        if (isBlank(dto.getPassword())) {
            throw new IllegalArgumentException("密码不能为空");
        }
        if (dto.getPassword().length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于6位");
        }
        if (isBlank(dto.getEmployeeId())) {
            throw new IllegalArgumentException("工号不能为空");
        }
        if (userInfoMapper.existsByEmployeeId(dto.getEmployeeId().trim())) {
            throw new IllegalArgumentException("工号已存在");
        }
        if (!isBlank(dto.getPhone()) && userInfoMapper.existsByPhone(dto.getPhone().trim())) {
            throw new IllegalArgumentException("手机号已被使用");
        }
        if (!isBlank(dto.getPhone()) && !dto.getPhone().trim().matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
        validateUserOrganization(dto);
    }

    private void validateUserOrganization(UserCreateDTO dto) {
        if (dto.getClassId() == null && dto.getGroupId() == null) {
            throw new IllegalArgumentException("班组或管理组至少选择一个");
        }
        if (dto.getSectionId() != null && dto.getPostId() == null) {
            throw new IllegalArgumentException("选择工段后必须选择主岗位");
        }
        if (dto.getSectionId() != null) {
            if (dto.getClassId() == null
                    || !Objects.equals(dto.getClassId(),
                    userOrgMapper.selectOrgParentIdById(dto.getSectionId()))) {
                throw new IllegalArgumentException("所选工段不属于当前班组");
            }
        }
        if (dto.getPostId() != null) {
            if (dto.getSectionId() == null
                    || !Objects.equals(dto.getSectionId(),
                    userProfileMapper.selectPostSectionId(dto.getPostId()))) {
                throw new IllegalArgumentException("主岗位不属于当前工段");
            }
        }
        if (dto.getSupportId() != null) {
            if (dto.getPostId() == null) {
                throw new IllegalArgumentException("选择辅岗位前必须选择主岗位");
            }
            if (dto.getSectionId() == null
                    || !Objects.equals(dto.getSectionId(),
                    userProfileMapper.selectPostSectionId(dto.getSupportId()))) {
                throw new IllegalArgumentException("辅岗位不属于当前工段");
            }
            if (Objects.equals(dto.getPostId(), dto.getSupportId())) {
                throw new IllegalArgumentException("主岗位和辅岗位不能相同");
            }
        }
        if (dto.getPartyGroupId() != null
                && (dto.getPartyId() == null
                || !Objects.equals(dto.getPartyId(),
                userOrgMapper.selectOrgParentIdById(dto.getPartyGroupId())))) {
            throw new IllegalArgumentException("党小组不属于当前党支部");
        }
        if (dto.getPartyGroupRole() != null && dto.getPartyGroupId() == null) {
            throw new IllegalArgumentException("选择小组职务前必须选择党小组");
        }
    }

    private void writeUserOrgs(Long userId, Long groupId, Long classId, Long sectionId, Long partyId) {
        writeUserOrgs(userId, groupId, classId, sectionId, partyId,
                null, null, null, null, null);
    }

    private void writeUserOrgs(Long userId, Long groupId, Long classId, Long sectionId, Long partyId,
                               String groupRole, String classRole, String partyRole,
                               Long partyGroupId, String partyGroupRole) {
        insertOrgRelation(userId, classId, "team", defaultRole(classRole, "成员"));
        insertOrgRelation(userId, groupId, "management", defaultRole(groupRole, "成员"));
        insertOrgRelation(userId, partyId, "party_branch", defaultRole(partyRole, "成员"));
        insertOrgRelation(userId, partyGroupId, "party_group", defaultRole(partyGroupRole, "成员"));
    }

    private void writeRegisterOrgs(Long userId, String classes, String party, String member) {
        String normalizedClass = normalizeTeamName(classes);
        if ("管理组".equals(normalizedClass)) {
            Long managementId = userOrgMapper.selectOrgIdByName("management", "管理组");
            if (managementId == null) {
                throw new IllegalArgumentException("管理组不存在");
            }
            insertOrgRelation(userId, managementId, "management", "成员");
        } else {
            Long classId = userOrgMapper.selectOrgIdByName("team", normalizedClass);
            if (classId == null) {
                throw new IllegalArgumentException("班组不存在：" + normalizedClass);
            }
            insertOrgRelation(userId, classId, "team", "成员");
        }

        Long partyId = resolvePartyOrgId(party);
        if (partyId != null) {
            insertOrgRelation(userId, partyId, "party_branch", "成员");
            Long partyGroupId = resolvePartyGroupOrgId(member, partyId);
            insertOrgRelation(userId, partyGroupId, "party_group", "成员");
        }
    }

    private void insertWorkshopRelation(Long userId) {
        Long workshopId = userOrgMapper.selectOrgIdByName("workshop", "制丝车间");
        insertOrgRelation(userId, workshopId, "workshop", "成员");
    }

    private void insertUserPostIfPresent(Long userId, UserCreateDTO dto) {
        if (dto.getPostId() == null) {
            return;
        }
        if (dto.getSectionId() == null) {
            throw new IllegalArgumentException("选择岗位时必须选择工段");
        }
        userProfileMapper.insertUserPost(
                userId, dto.getPostId(), "PRIMARY", resolveLine(dto.getPostId(), dto.getLine()));
        if (dto.getSupportId() != null) {
            String supportRequested = isBlank(dto.getSupportLine()) ? dto.getLine() : dto.getSupportLine();
            userProfileMapper.insertUserPost(
                    userId, dto.getSupportId(), "SUPPORT", resolveLine(dto.getSupportId(), supportRequested));
        }
    }

    private void insertOrgRelation(Long userId, Long orgId, String relationType, String roleName) {
        if (orgId == null) {
            return;
        }
        Long roleId = userOrgMapper.selectRoleIdByName(relationType, defaultRole(roleName, "成员"));
        if (roleId == null) {
            roleId = userOrgMapper.selectRoleIdByName(relationType, "成员");
        }
        if (roleId == null) {
            throw new IllegalArgumentException("未配置组织角色：" + relationType + "/" + roleName);
        }
        userOrgMapper.insertUserOrg(userId, orgId, relationType, roleId, 1);
    }

    private String resolveLine(Long postId, String requestedLine) {
        String scope = userProfileMapper.selectPostLineScope(postId);
        if ("ALL".equals(scope)) {
            return null;
        }
        if (isBlank(requestedLine) || "-".equals(requestedLine.trim())) {
            throw new IllegalArgumentException("该岗位必须选择所属线别");
        }
        String line = requestedLine.trim().toUpperCase();
        if (!"A".equals(line) && !"B".equals(line) && !"C".equals(line) && !"B/C".equals(line)) {
            throw new IllegalArgumentException("岗位线别不正确");
        }
        return line;
    }

    private String inferLineScope(String postName) {
        if ("预混柜".equals(postName)
                || "储叶柜".equals(postName)
                || "混丝柜".equals(postName)
                || "丝库".equals(postName)
                || "膨化烟丝掺兑".equals(postName)) {
            return "ALL";
        }
        return "SPECIFIC";
    }

    private Long resolveTeamOrgId(String classes) {
        if (isBlank(classes) || "管理组".equals(classes)) {
            return null;
        }
        return userOrgMapper.selectOrgIdByName("team", normalizeTeamName(classes));
    }

    private Long resolvePartyOrgId(String party) {
        if (isBlank(party) || "-".equals(party)) {
            return null;
        }
        String normalized = normalizePartyName(party);
        return userOrgMapper.selectOrgIdByName("party_branch", normalized);
    }

    private Long resolvePartyGroupOrgId(String member, Long partyBranchId) {
        if (isBlank(member) || "-".equals(member)) {
            return null;
        }
        return userOrgMapper.selectOrgIdByNameAndParent(
                "party_group",
                member.trim(),
                partyBranchId
        );
    }

    private String normalizeTeamName(String classes) {
        if ("电气组".equals(classes) || "电工班".equals(classes)) {
            return "电工班";
        }
        if ("维修组".equals(classes) || "维修班".equals(classes)) {
            return "维修班";
        }
        return classes;
    }

    private String normalizePartyName(String party) {
        if (party.startsWith("第一")) {
            return "第一党支部";
        }
        if (party.startsWith("第二")) {
            return "第二党支部";
        }
        return party;
    }

    private String normalizeSectionName(String section) {
        return "中控".equals(section) ? "中控室" : section;
    }

    private String normalizeSystemRole(String role) {
        // 公开注册只能创建普通用户，管理员由后台分配。
        return "USER";
    }

    private String generateEmployeeId() {
        return "U" + System.currentTimeMillis()
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String firstValue(String value) {
        if (isBlank(value) || "-".equals(value)) {
            return null;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            if (!part.trim().isEmpty() && !"-".equals(part.trim())) {
                return part.trim();
            }
        }
        return null;
    }

    private String defaultRole(String role, String defaultRole) {
        return isBlank(role) ? defaultRole : role;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public List<OrgOptionDTO> getOrgOptions(String orgType) {
        return userOrgMapper.selectOrgOptions(orgType);
    }

    public List<OrgRoleOptionDTO> getOrgRoleOptions(String orgType) {
        return userOrgMapper.selectOrgRoleOptions(orgType);
    }

    public List<PostOptionDTO> getPostOptions() {
        return userProfileMapper.selectPostOptions();
    }
}
