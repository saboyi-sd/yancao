package com.office.yancao.mapper;

import com.office.yancao.entity.ReturnTobaccoBox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReturnTobaccoBoxMapper {

    int batchInsert(@Param("list") List<ReturnTobaccoBox> boxes);

    List<ReturnTobaccoBox> selectByRecordIds(@Param("recordIds") List<Long> recordIds);

    int deleteByRecordId(@Param("recordId") Long recordId);
}
