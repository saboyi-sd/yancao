package com.office.yancao.controller.admin;

import com.office.yancao.dto.OrgOptionDTO;
import com.office.yancao.dto.OrgRoleOptionDTO;
import com.office.yancao.dto.PostOptionDTO;
import com.office.yancao.dto.UserCreateDTO;
import com.office.yancao.dto.UserUpdateDTO;
import com.office.yancao.service.UserService;
import com.office.yancao.untils.JwtUtil;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RequestMapping("/api/userAdmin")
@RestController
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/add")
    public Result<Long> addUser(@RequestBody UserCreateDTO dto, HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        if (!userService.canCreateUser(userId)) {
            return Result.fail(403, "没有权限新增员工");
        }
        try {
            Long createdUserId = userService.addUser(dto);
            return Result.success(createdUserId);
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("新增员工失败");
        }
    }

    @GetMapping("/org/options")
    public Result<List<OrgOptionDTO>> getOrgOptions(@RequestParam(required = false) String orgType) {
        return Result.success(userService.getOrgOptions(orgType));
    }

    @GetMapping("/org/roles")
    public Result<List<OrgRoleOptionDTO>> getOrgRoleOptions(@RequestParam String orgType) {
        return Result.success(userService.getOrgRoleOptions(orgType));
    }

    @GetMapping("/post/options")
    public Result<List<PostOptionDTO>> getPostOptions() {
        return Result.success(userService.getPostOptions());
    }

    @PutMapping("/update")
    public Result<Void> updateUserInfo(@RequestBody UserUpdateDTO user, HttpServletRequest request) {
        Long userId = resolveCurrentUserId(request);
        if (userId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        if (!userService.canManageUser(userId, user.getId())) {
            return Result.fail(403, "没有权限修改别人信息");
        }
        try {
            userService.updateUser(user);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        } catch (Exception e) {
            return Result.fail("修改员工失败");
        }
    }

    @DeleteMapping("/batch")
    public Result<Integer> deleteUsers(@RequestBody List<Long> userIds, HttpServletRequest request) {
        Long managerId = resolveCurrentUserId(request);
        if (managerId == null) {
            return Result.fail(401, "登录状态已失效");
        }
        if (!userService.canCreateUser(managerId)) {
            return Result.fail(403, "没有权限删除员工");
        }
        try {
            return Result.success(userService.deleteUsers(userIds, managerId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    private Long resolveCurrentUserId(HttpServletRequest request) {
        String token = resolveToken(request);
        if (token == null) {
            return null;
        }
        try {
            return Long.valueOf(jwtUtil.getUserIdFromToken(token));
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        return token.startsWith("Bearer ") ? token.substring(7) : token;
    }
}
