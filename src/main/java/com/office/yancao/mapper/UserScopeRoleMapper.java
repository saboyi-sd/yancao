package com.office.yancao.mapper;

import com.office.yancao.entity.UserScopeRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserScopeRoleMapper {
    List<UserScopeRole> selectActiveByUser(@Param("userId") Long userId, @Param("date") LocalDate date);

    int countActive(@Param("userId") Long userId,
                    @Param("roleCode") String roleCode,
                    @Param("scopeType") String scopeType,
                    @Param("scopeId") Long scopeId,
                    @Param("date") LocalDate date);

    int upsert(UserScopeRole role);

    int delete(Long id);

    int deactivateByUserId(@Param("userId") Long userId);

    List<UserScopeRole> selectAll();

    List<Map<String, Object>> selectSectionOptions();

    List<Map<String, Object>> selectTeamOptions();
}
