package com.office.yancao.mapper;

import com.office.yancao.dto.OrgOptionDTO;
import com.office.yancao.dto.OrgRoleOptionDTO;
import com.office.yancao.dto.UserClassDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserOrgMapper {

    UserClassDTO selectPrimaryClassByUserId(@Param("userId") Long userId, @Param("classes") String classes);

    List<OrgOptionDTO> selectOrgOptions(@Param("orgType") String orgType);

    OrgOptionDTO selectOrgById(@Param("orgId") Long orgId);

    List<OrgRoleOptionDTO> selectOrgRoleOptions(@Param("orgType") String orgType);

    int insertUserOrg(@Param("userId") Long userId,
                      @Param("orgId") Long orgId,
                      @Param("relationType") String relationType,
                      @Param("roleId") Long roleId,
                      @Param("isCurrent") Integer isCurrent);

    Long selectRoleIdByName(@Param("orgType") String orgType,
                            @Param("roleName") String roleName);

    int deleteByUserId(@Param("userId") Long userId);

    int deactivateByUserId(@Param("userId") Long userId);

    Long selectOrgIdByName(@Param("orgType") String orgType, @Param("orgName") String orgName);

    Long selectOrgIdByNameAndParent(@Param("orgType") String orgType,
                                    @Param("orgName") String orgName,
                                    @Param("parentId") Long parentId);

    Long selectOrgParentIdById(@Param("orgId") Long orgId);

    Long selectSectionIdByNameAndParent(@Param("orgName") String orgName,
                                        @Param("parentId") Long parentId);
}
