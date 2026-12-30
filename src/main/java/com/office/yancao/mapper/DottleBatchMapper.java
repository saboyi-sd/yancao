package com.office.yancao.mapper;

import com.office.yancao.dto.BatchDottleQueryDTO;
import com.office.yancao.entity.DottleBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface DottleBatchMapper {

    List<DottleBatch> selectBatchList(@Param("brandId") String brandId);

    /** 按批次号（业务字段 batch_id）查找批次（行锁） */
    DottleBatch selectByBatchIdForUpdate(@Param("batchId") String batchId);

//    DottleBatch selectByBatchId(@Param("batchId") String batchId);
//
//    List<DottleBatch> selectByBrandId(@Param("brandId") Long brandId);

    List<DottleBatch> queryExpireBatch();

    int updateBatchRemaining(@Param("id") Long id,
                             @Param("remainingBags") Integer remainingBags,
                             @Param("remainingWeight") BigDecimal remainingWeight);

    int insert(DottleBatch batch);

    DottleBatch selectByIdForUpdate(@Param("id") Long id);

    DottleBatch selectDetailById(@Param("id") Long id);

    int update(DottleBatch batch);

    int deleteById(@Param("id") Long id);

    List<DottleBatch> queryAdminBatch(Map<String, Object> params);

    int updateStatusAndDaysRemaining();

    // 查询过期并且没有退回天水的烟丝
    //List<DottleBatch> queryExpireBatch();

    // int updateBatchStatus(@Param("id") Long id, @Param("status") Integer status);
}
