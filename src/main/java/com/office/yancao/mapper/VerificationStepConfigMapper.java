package com.office.yancao.mapper;

import com.office.yancao.entity.VerificationStepConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VerificationStepConfigMapper {
    VerificationStepConfig selectByCode(String stepCode);
}
