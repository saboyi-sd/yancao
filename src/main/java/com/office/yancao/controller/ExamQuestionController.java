package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.entity.ExamQuestion;
import com.office.yancao.service.ExamQuestionService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考试题库 / 每日一练 / 等级考试
 */
@RestController
@RequestMapping("/api/exam")
@RequiredArgsConstructor
public class ExamQuestionController {

    private final ExamQuestionService examQuestionService;

    /**
     * 每日一练：随机生成当天题目（默认5道）
     */
    @GetMapping("/daily")
    public Result<List<ExamQuestion>> daily(@RequestParam(value = "count", required = false) Integer count,
                                            @RequestParam(value = "category", required = false) String category) {
        return Result.success(examQuestionService.dailyQuestions(count, category));
    }

    /**
     * 管理端分页查询题库
     */
    @GetMapping("/question/page")
    public Result<PageInfo<ExamQuestion>> page(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "level", required = false) Integer level,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(examQuestionService.page(category, level, keyword, status, pageNum, pageSize));
    }

    /**
     * 管理端题库分类列表
     */
    @GetMapping("/question/categories")
    public Result<List<String>> categories() {
        return Result.success(examQuestionService.listCategories());
    }

    @GetMapping("/question/{id}")
    public Result<ExamQuestion> detail(@PathVariable Long id) {
        try {
            return Result.success(examQuestionService.getById(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PostMapping("/question/save")
    public Result<Long> save(@RequestBody ExamQuestion question) {
        try {
            return Result.success(examQuestionService.create(question));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PutMapping("/question/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ExamQuestion question) {
        try {
            examQuestionService.update(id, question);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @DeleteMapping("/question/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            examQuestionService.delete(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }
}
