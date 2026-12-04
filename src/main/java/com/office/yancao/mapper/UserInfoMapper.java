package com.office.yancao.mapper;

import com.office.yancao.entity.UserInfo;
import com.office.yancao.dto.UserUpdateDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserInfoMapper {
    int insertUserInfo(UserInfo userInfo);

    int updateUserInfo(UserUpdateDTO userInfo);

    int deactivateById(@Param("id") Long id);

    UserInfo selectById(@Param("id") Long id);

    UserInfo selectByUsername(@Param("username") String username);

    boolean existsByEmployeeId(@Param("employeeId") String employeeId);

    boolean existsByPhone(@Param("phone") String phone);

    List<UserInfo> selectAll();
}
