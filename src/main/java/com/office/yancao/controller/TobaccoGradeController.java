package com.office.yancao.controller;

import com.office.yancao.dto.TobaccoGradeDTO;
import com.office.yancao.entity.TobaccoGrade;
import com.office.yancao.service.TobaccoGradeService;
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

@RestController
@RequestMapping("/api/tobacco-grade")
@RequiredArgsConstructor
public class TobaccoGradeController {

    private final TobaccoGradeService tobaccoGradeService;

    @GetMapping("/all")
    public Result<List<TobaccoGrade>> getAllTobaccoGrades() {
        return Result.success(tobaccoGradeService.findAll());
    }

    @GetMapping("/options")
    public Result<List<TobaccoGrade>> getOptionsByLine(@RequestParam String lineCode) {
        try {
            return Result.success(tobaccoGradeService.findOptionsByLine(lineCode));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @GetMapping
    public Result<List<TobaccoGradeDTO>> listAllWithLines() {
        return Result.success(tobaccoGradeService.findAllWithLines());
    }

    @GetMapping("/{id}")
    public Result<TobaccoGradeDTO> getTobaccoGradeById(@PathVariable Long id) {
        try {
            return Result.success(tobaccoGradeService.findByIdWithLines(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(404, e.getMessage());
        }
    }

    @GetMapping("/grade/{gradeName}")
    public Result<List<TobaccoGrade>> getTobaccoGradesByGradeName(
            @PathVariable String gradeName) {
        return Result.success(tobaccoGradeService.findByGradeName(gradeName));
    }

    @PostMapping
    public Result<Long> addTobaccoGrade(@RequestBody TobaccoGradeDTO dto) {
        try {
            return Result.success(tobaccoGradeService.create(dto));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public Result<Void> updateTobaccoGrade(
            @PathVariable Long id,
            @RequestBody TobaccoGradeDTO dto) {
        try {
            tobaccoGradeService.update(id, dto);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTobaccoGrade(@PathVariable Long id) {
        try {
            tobaccoGradeService.delete(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }
}
