package com.office.yancao.mapper;

import com.office.yancao.entity.ShiftHandover;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import com.office.yancao.dto.admin.AdminWorkOrderQueryDTO;
import com.office.yancao.dto.UserPostAssignmentDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Mapper
public interface WorkOrderMapper {

    WorkOrder selectById(Long id);

    WorkOrder selectByIdForUpdate(Long id);

    WorkOrder selectByBatchNo(String batchNo);

    List<WorkOrder> selectOrdersForTeam(@Param("teamCode") String teamCode,
                                        @Param("productionDate") LocalDate productionDate,
                                        @Param("shiftType") String shiftType);

    List<WorkOrder> selectOrdersForSections(@Param("sectionIds") List<Long> sectionIds,
                                            @Param("date") LocalDate date);

    List<WorkOrder> selectActiveForWorkshop(@Param("date") LocalDate date);

    List<WorkOrder> selectAllActive(@Param("date") LocalDate date);

    List<WorkOrder> selectAdminPage(AdminWorkOrderQueryDTO query);

    int insertWorkOrder(WorkOrder order);

    int updateOrderAssignment(@Param("orderId") Long orderId,
                              @Param("teamCode") String teamCode,
                              @Param("productionDate") LocalDate productionDate,
                              @Param("shiftType") String shiftType);

    int updateAdminWorkOrder(WorkOrder order);

    int updatePendingTaskAssignmentByAdmin(@Param("orderId") Long orderId,
                                           @Param("teamCode") String teamCode,
                                           @Param("productionDate") LocalDate productionDate,
                                           @Param("shiftType") String shiftType);

    int softDelete(@Param("orderId") Long orderId, @Param("deletedBy") Long deletedBy);

    int markOrderCompleted(Long orderId);

    int countIncompleteTasks(Long workOrderId);

    List<WorkOrderTask> selectTasksByOrder(Long workOrderId);

    WorkOrderTask selectTaskByOrderAndSegmentForUpdate(@Param("workOrderId") Long workOrderId,
                                                       @Param("segmentCode") String segmentCode);

    WorkOrderTask selectTaskById(Long id);

    int insertTask(WorkOrderTask task);

    int updateTaskOperator(@Param("taskId") Long taskId,
                           @Param("operatorId") Long operatorId,
                           @Param("teamCode") String teamCode,
                           @Param("shiftDate") LocalDate shiftDate,
                           @Param("shiftType") String shiftType,
                           @Param("dataCount") Integer dataCount,
                           @Param("version") Integer version);

    int updateTaskSectionApproved(@Param("taskId") Long taskId,
                                  @Param("approverId") Long approverId,
                                  @Param("version") Integer version);

    int updateTaskFollowerVerified(@Param("taskId") Long taskId,
                                   @Param("approverId") Long approverId,
                                   @Param("version") Integer version);

    int updateTaskWorkshopVerified(@Param("taskId") Long taskId,
                                   @Param("approverId") Long approverId,
                                   @Param("version") Integer version);

    int updateTaskException(@Param("taskId") Long taskId,
                            @Param("currentStep") String currentStep,
                            @Param("version") Integer version);

    List<WorkOrderTask> selectPendingTasksForHandover(Long workOrderId);

    int transferPendingTasks(@Param("workOrderId") Long workOrderId,
                             @Param("teamCode") String teamCode,
                             @Param("shiftDate") LocalDate shiftDate,
                             @Param("shiftType") String shiftType);

    int insertVerificationRecord(@Param("workOrderId") Long workOrderId,
                                 @Param("taskId") Long taskId,
                                 @Param("actionCode") String actionCode,
                                 @Param("stepCode") String stepCode,
                                 @Param("operatorId") Long operatorId,
                                 @Param("operatorName") String operatorName,
                                 @Param("teamCode") String teamCode,
                                 @Param("shiftDate") LocalDate shiftDate,
                                 @Param("shiftType") String shiftType,
                                 @Param("resultJson") String resultJson,
                                 @Param("remark") String remark);

    ShiftHandover selectPendingHandoverByOrder(Long workOrderId);

    ShiftHandover selectPendingHandoverForIncoming(@Param("workOrderId") Long workOrderId,
                                                   @Param("teamCode") String teamCode,
                                                   @Param("shiftDate") LocalDate shiftDate,
                                                   @Param("shiftType") String shiftType);

    int insertHandover(ShiftHandover handover);

    int confirmHandover(@Param("handoverId") Long handoverId,
                        @Param("confirmedBy") Long confirmedBy,
                        @Param("remark") String remark);

    int rejectHandover(@Param("handoverId") Long handoverId,
                       @Param("confirmedBy") Long confirmedBy,
                       @Param("remark") String remark);

    Long selectTeamOrgIdByCode(String teamCode);

    Long selectTeamOrgIdByUserId(Long userId);

    String selectTeamCodeByUserId(Long userId);

    String selectTeamRoleCodeByUserId(Long userId);

    String selectTeamCodeByOrgId(Long orgId);

    List<Long> selectSectionIdsByUserId(Long userId);

    List<String> selectPostNamesByUserId(Long userId);

    List<UserPostAssignmentDTO> selectUserPostAssignments(Long userId);


    List<WorkOrderTask> selectTasksByOrderAndSections(@Param("workOrderId") Long workOrderId,
                                                      @Param("sectionIds") List<Long> sectionIds);

    int insertLegacyVerificationData(@Param("batchId") String batchId,
                                     @Param("brand") String brand,
                                     @Param("segment") String segment,
                                     @Param("verificationResult") String verificationResult,
                                     @Param("dataCount") Integer dataCount,
                                     @Param("operatorId") Long operatorId);

    List<ShiftHandover> selectHandoversByOrder(Long workOrderId);

    List<WorkOrderTask> selectTasksByOrderAndTeam(@Param("workOrderId") Long workOrderId,
                                                  @Param("teamCode") String teamCode,
                                                  @Param("shiftDate") LocalDate shiftDate,
                                                  @Param("shiftType") String shiftType);
}
