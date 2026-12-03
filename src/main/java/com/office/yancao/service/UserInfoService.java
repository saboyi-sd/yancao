package com.office.yancao.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.LoginDTO;
import com.office.yancao.dto.UserFullInfoDTO;
import com.office.yancao.dto.admin.UserQuery;
import com.office.yancao.mapper.UserProfileMapper;
import com.office.yancao.untils.CurrentUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserInfoService {

    private final UserService userService;
    private final UserProfileMapper userProfileMapper;


    public Map<String, Object> findByUsername(LoginDTO loginDTO) {
        return userService.findByUsername(loginDTO);
    }

//    public List<UserFullInfoDTO> getUserByClass(String shift) {
//        return userProfileMapper.selectAllUserByClass(shift);
//    }

    public PageInfo<UserFullInfoDTO> pageByUser(UserQuery userQuery) {
        userQuery.setUserId(CurrentUserContext.requireUserId());
        PageHelper.startPage(userQuery.getPageNum(), userQuery.getPageSize());
        List<UserFullInfoDTO> userFullInfoDTOS = userProfileMapper.selectUserClassFullInfo(
                userQuery.getUserId(),
                userQuery.getUsername()
        );
        return new PageInfo<>(userFullInfoDTOS);

    }
}
