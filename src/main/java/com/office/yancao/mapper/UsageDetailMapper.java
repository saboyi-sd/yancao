package com.office.yancao.mapper;

import com.office.yancao.entity.UsageDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UsageDetailMapper {
    int batchInsert(List<UsageDetail> list);

    List<UsageDetail> selectByRecordId(@Param("recordId") Long recordId);

    int deleteByRecordId(@Param("recordId") Long recordId);

    int sumQuantity(@Param("recordId") Long recordId,
                    @Param("materialType") String materialType);
}
