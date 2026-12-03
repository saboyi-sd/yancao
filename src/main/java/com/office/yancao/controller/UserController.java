package com.office.yancao.controller;

import com.office.yancao.dto.LoginDTO;

import com.office.yancao.dto.RegisterDTO;
import com.office.yancao.entity.User;
import com.office.yancao.service.UserService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 用户控制器
 * 处理用户登录和注册等功能
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户登录接口
     * @param loginDTO 登录请求参数
     * @return 登录结果，包含token和用户信息
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginDTO loginDTO){
        Map<String, Object> byUsername = userService.findByUsername(loginDTO);
        if (Objects.equals("200", byUsername.get("code"))) {
            return Result.success(byUsername);
        }else {
            return Result.fail(resolveCode(byUsername), String.valueOf(byUsername.get("msg")));
        }
    }

    private int resolveCode(Map<String, Object> result) {
        try {
            return Integer.parseInt(String.valueOf(result.get("code")));
        } catch (NumberFormatException e) {
            return 500;
        }
    }

    /**
     * 用户注册接口
     * 匿名访问，无需Token鉴权
     * @param registerDTO 注册请求参数
     * @return 注册结果
     */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterDTO registerDTO){
        try {
            Map<String, Object> result = userService.register(registerDTO);
            if ((int) result.get("code") == 200) {
                return Result.success(result);
            }
            return Result.fail((int) result.get("code"), (String) result.get("msg"));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping("/all")
    public Result<List<User>> listUsers() {
        return Result.success(userService.listUsers());
    }

    @GetMapping("/current")
    public Result<Map<String, Object>> currentUser() {
        return Result.success(userService.getCurrentUserInfo());
    }
}

