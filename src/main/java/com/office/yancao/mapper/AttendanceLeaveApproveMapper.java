package com.office.yancao.mapper;

import com.office.yancao.entity.AttendanceLeaveApprove;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 请假审批记录Mapper接口
 */
@Mapper
public interface AttendanceLeaveApproveMapper {

    /**
     * 插入审批记录
     * @param approve 审批记录对象
     * @return 影响行数
     */
    int insert(AttendanceLeaveApprove approve);

    /**
     * 更新审批记录
     * @param approve 审批记录对象
     * @return 影响行数
     */
    int update(AttendanceLeaveApprove approve);

    /**
     * 根据申请ID和审批角色查询审批记录
     * @param applyId 申请ID
     * @param approveRole 审批角色
     * @return 审批记录
     */
    AttendanceLeaveApprove findByApplyIdAndRole(@Param("applyId") Long applyId, 
                                               @Param("approveRole") String approveRole);

    /**
     * 根据申请ID查询所有审批记录
     * @param applyId 申请ID
     * @return 审批记录列表
     */
    List<AttendanceLeaveApprove> findByApplyId(@Param("applyId") Long applyId);

    /**
     * 根据申请ID删除审批记录
     * @param applyId 申请ID
     * @return 影响行数
     */
    int deleteByApplyId(@Param("applyId") Long applyId);

    /**
     * 根据审批人ID和审批状态查询审批记录
     * @param approveUser 审批人ID
     * @param approveStatus 审批状态
     * @return 审批记录列表
     */
    List<AttendanceLeaveApprove> findByApproverAndStatus(@Param("approveUser") Long approveUser, 
                                                        @Param("approveStatus") String approveStatus);

    /**
     * 根据申请ID和审批状态查询审批记录
     * @param applyId 申请ID
     * @param approveStatus 审批状态
     * @return 审批记录列表
     */
    List<AttendanceLeaveApprove> findByApplyIdAndStatus(@Param("applyId") Long applyId, 
                                                       @Param("approveStatus") String approveStatus);
}