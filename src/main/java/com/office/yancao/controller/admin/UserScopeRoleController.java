package com.office.yancao.controller.admin;

import com.office.yancao.dto.UserScopeRoleDTO;
import com.office.yancao.entity.UserScopeRole;
import com.office.yancao.service.UserScopeRoleService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/user-scope-roles")
@RequiredArgsConstructor
@Validated
public class UserScopeRoleController {

    private final UserScopeRoleService userScopeRoleService;

    @GetMapping
    public Result<List<UserScopeRole>> list() {
        return Result.success(userScopeRoleService.list());
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.success(userScopeRoleService.options());
    }

    @PostMapping
    public Result<UserScopeRole> save(@Valid @RequestBody UserScopeRoleDTO dto) {
        return Result.success(userScopeRoleService.save(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(userScopeRoleService.delete(id));
    }
}
