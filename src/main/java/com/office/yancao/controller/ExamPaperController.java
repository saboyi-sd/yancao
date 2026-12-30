package com.office.yancao.controller;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.ExamPaperSubmitDTO;
import com.office.yancao.entity.ExamPaper;
import com.office.yancao.service.ExamPaperService;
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
import java.util.Map;

/**
 * 等级考试试卷（一级~五级）：题库逐题组卷 / 试卷图片
 */
@RestController
@RequestMapping("/api/exam")
@RequiredArgsConstructor
public class ExamPaperController {

    private final ExamPaperService examPaperService;

    /**
     * App：一级~五级试卷概况（题量、试卷类型）
     */
    @GetMapping("/levels")
    public Result<List<Map<String, Object>>> levels() {
        return Result.success(examPaperService.levelSummary());
    }

    /**
     * App：按等级 + 作答方式获取试卷详情（paperType 不传时返回该等级第一张试卷）
     */
    @GetMapping("/paper")
    public Result<Map<String, Object>> paper(@RequestParam("level") Integer level,
                                             @RequestParam(value = "paperType", required = false) String paperType) {
        try {
            return Result.success(examPaperService.paperDetail(level, paperType));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * App：图片试卷交卷判分
     */
    @PostMapping("/paper/submit")
    public Result<Map<String, Object>> submit(@RequestBody ExamPaperSubmitDTO dto) {
        try {
            return Result.success(examPaperService.grade(dto.getPaperId(), dto.getAnswers()));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /**
     * 管理端分页查询试卷
     */
    @GetMapping("/paper/page")
    public Result<PageInfo<ExamPaper>> page(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "level", required = false) Integer level,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(examPaperService.page(level, status, pageNum, pageSize));
    }

    @GetMapping("/paper/{id}")
    public Result<ExamPaper> detail(@PathVariable Long id) {
        try {
            return Result.success(examPaperService.getById(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PostMapping("/paper/save")
    public Result<Long> save(@RequestBody ExamPaper paper) {
        try {
            return Result.success(examPaperService.create(paper));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PutMapping("/paper/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ExamPaper paper) {
        try {
            examPaperService.update(id, paper);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @DeleteMapping("/paper/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            examPaperService.delete(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }
}
