package com.office.yancao.mapper;

import com.office.yancao.entity.VerificationSegment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface VerificationSegmentMapper {
    List<VerificationSegment> selectAllActive();

    VerificationSegment selectByCode(@Param("segmentCode") String segmentCode);

    VerificationSegment selectByName(@Param("segmentName") String segmentName);
}
