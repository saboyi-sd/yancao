package com.office.yancao.controller.admin;

import com.office.yancao.dto.admin.LearningCategoryDTO;
import com.office.yancao.service.admin.LearningCategoryService;
import com.office.yancao.untils.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/learning/categories")
public class LearningCategoryController {

    private final LearningCategoryService categoryService;

    public LearningCategoryController(LearningCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public Result<List<LearningCategoryDTO>> list() {
        return Result.success(categoryService.listEnabled());
    }
}
