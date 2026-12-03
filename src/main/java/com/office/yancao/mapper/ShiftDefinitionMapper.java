package com.office.yancao.mapper;

import com.office.yancao.entity.ShiftDefinition;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ShiftDefinitionMapper {
    List<ShiftDefinition> selectAll();
}
