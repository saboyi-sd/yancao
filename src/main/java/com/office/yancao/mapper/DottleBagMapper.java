package com.office.yancao.mapper;

import com.office.yancao.entity.DottleBag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DottleBagMapper {
    int batchInsert(@Param("list") List<DottleBag> bags);

    List<DottleBag> selectByBatchId(@Param("batchId") Long batchId); // is_deleted=0 按 seq 升序

    int deleteByBatchId(@Param("batchId") Long batchId);             // 重称/删除批次时物理清理

    int updatePeelDate(@Param("id") Long id,
                       @Param("peelDate") String peelDate,
                       @Param("expireDate") String expireDate);     // 修改剥制日期（连带更新过期日期）
}
