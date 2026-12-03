package com.office.yancao.service.admin;

import com.office.yancao.dto.admin.LearningCategoryDTO;
import com.office.yancao.mapper.admin.LearningCategoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LearningCategoryService {

    private final LearningCategoryMapper categoryMapper;

    public LearningCategoryService(LearningCategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Transactional(readOnly = true)
    public List<LearningCategoryDTO> listEnabled() {
        return categoryMapper.selectEnabled();
    }
}
