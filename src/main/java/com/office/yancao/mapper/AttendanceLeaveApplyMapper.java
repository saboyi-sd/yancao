package com.office.yancao.mapper;

import com.office.yancao.entity.AttendanceLeaveApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 请假申请Mapper接口
 */
@Mapper
public interface AttendanceLeaveApplyMapper {

    /**
     * 插入请假申请
     * @param apply 申请对象
     * @return 影响行数
     */
    int insert(AttendanceLeaveApply apply);

    /**
     * 更新请假申请
     * @param apply 申请对象
     * @return 影响行数
     */
    int update(AttendanceLeaveApply apply);

    int countOverlapping(@Param("userId") Long userId,
                         @Param("startTime") java.time.LocalDateTime startTime,
                         @Param("endTime") java.time.LocalDateTime endTime);

    /**
     * 根据ID查询请假申请
     * @param id 主键ID
     * @return 申请对象
     */
    AttendanceLeaveApply selectById(@Param("id") Long id);

    /**
     * 根据用户ID查询请假申请
     * @param userId 用户ID
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据状态查询请假申请
     * @param status 申请状态
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectByStatus(@Param("status") String status, @Param("approveRole") String approveRole);

    /**
     * 根据班组和状态查询请假申请
     * @param groupName 班组名称
     * @param status 申请状态
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectByGroupAndStatus(@Param("groupName") String groupName, 
                                                     @Param("status") String status);

    /**
     * 查询所有请假申请
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectAll();

    /**
     * 根据审批人角色查询待审批的申请
     * @param groupName 班组名称（用于班长审批）
     * @param status 申请状态
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectPendingApprovalsByGroup(@Param("groupName") String groupName, 
                                                            @Param("status") String status,
                                                             @Param("approveRole") String approveRole);

    /**
     * 分页查询请假申请列表（PC端使用）
     * @param status 请假状态
     * @param leaveType 请假类型
     * @param username 请假人名字
     * @param role 查询人角色
     * @param groupName 查询人所在班组
     * @param approveStatus 审批状态（PENDING/APPROVED/REJECTED）
     * @param approveRole 审批角色（GROUP/DEPT）
     * @return 申请列表
     */
    List<AttendanceLeaveApply> selectLeaveList(@Param("status") String status,
                                              @Param("leaveType") String leaveType,
                                              @Param("username") String username,
                                              @Param("role") String role,
                                              @Param("groupName") String groupName,
                                              @Param("approveStatus") String approveStatus,
                                              @Param("approveRole") String approveRole);

    /**
     * 统计请假申请总数（PC端使用）
     * @param status 请假状态
     * @param leaveType 请假类型
     * @param username 请假人名字
     * @param role 查询人角色
     * @param groupName 查询人所在班组
     * @return 总数
     */
    int countLeaveList(@Param("status") String status,
                      @Param("leaveType") String leaveType,
                      @Param("username") String username,
                      @Param("role") String role,
                      @Param("groupName") String groupName);
}
