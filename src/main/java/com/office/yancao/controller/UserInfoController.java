package com.office.yancao.controller;


import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.LoginDTO;
import com.office.yancao.dto.UserFullInfoDTO;
import com.office.yancao.dto.admin.UserQuery;
import com.office.yancao.service.UserInfoService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/userInfo")
@RequiredArgsConstructor
public class UserInfoController {

    private final UserInfoService userService;

    /**
     * 更新后用户登录接口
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
     * 查询所有班级用户
     */
//    @GetMapping("/getUserByClass")
//    public Result<List<UserFullInfoDTO>> getUserByClass(){
//        List<UserFullInfoDTO> shifts = userService.getUserByClass("甲班");
//        return Result.success(shifts);
//    }

    /**
     * 分页查询所有班级用户
     */
    @GetMapping("/pageByUser")
    public Result<PageInfo<UserFullInfoDTO>> pageByUser(UserQuery query){
        PageInfo<UserFullInfoDTO> shifts = userService.pageByUser(query);
        return Result.success(shifts);
    }
}
