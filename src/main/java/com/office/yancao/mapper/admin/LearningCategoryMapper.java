package com.office.yancao.mapper.admin;

import com.office.yancao.dto.admin.LearningCategoryDTO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LearningCategoryMapper {

    List<LearningCategoryDTO> selectEnabled();
}
