package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 考试题库（每日一练）
@Data
public class ExamQuestion {
    private Long id;
    private String category;        // 题目分类
    private Integer level;          // 等级：0通用 1~5级
    private String questionType;    // 题型：SINGLE/MULTI/JUDGE
    private String questionTitle;   // 题干
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String answer;          // 正确答案（多选逗号分隔）
    private String analysis;        // 答案解析
    private Integer difficulty;     // 难度 1易 2中 3难
    private Integer status;         // 1启用 0停用
    private Integer isDeleted;      // 0否 1是
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
