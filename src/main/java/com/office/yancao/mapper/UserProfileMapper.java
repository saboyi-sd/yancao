package com.office.yancao.mapper;

import com.office.yancao.dto.OrgDTO;
import com.office.yancao.dto.OrgMemberDTO;
import com.office.yancao.dto.PostDTO;
import com.office.yancao.dto.PostOptionDTO;
import com.office.yancao.dto.UserFullInfoDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserProfileMapper {

    List<OrgDTO> selectUserOrgs(@Param("userId") Long userId);

    PostDTO selectUserPosts(@Param("userId") Long userId);

    List<OrgMemberDTO> selectMembersByOrg(@Param("orgId") Long orgId);

    UserFullInfoDTO selectUserFullInfo(@Param("userId") Long userId);

    List<UserFullInfoDTO> selectUserClassFullInfo(@Param("userId") Long userId,
                                                  @Param("username") String username);

    List<PostOptionDTO> selectPostOptions();

    int insertUserPost(@Param("userId") Long userId,
                       @Param("postId") Long postId,
                       @Param("assignmentType") String assignmentType,
                       @Param("lineCode") String lineCode);

    int deleteUserPosts(@Param("userId") Long userId);

    int deactivateUserPosts(@Param("userId") Long userId);

    Long selectPostIdByNameAndSection(@Param("postName") String postName,
                                      @Param("sectionId") Long sectionId);

    Long selectPostSectionId(@Param("postId") Long postId);

    String selectPostLineScope(@Param("postId") Long postId);

    int insertPost(@Param("postName") String postName,
                   @Param("sectionId") Long sectionId,
                   @Param("lineScope") String lineScope);
}
