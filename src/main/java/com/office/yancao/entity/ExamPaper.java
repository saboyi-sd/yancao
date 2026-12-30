package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 等级考试试卷（一级~五级）
@Data
public class ExamPaper {
    private Long id;
    private String title;           // 试卷名称
    private Integer level;          // 等级 1~5
    private String paperType;       // QUESTION=题库逐题组卷 IMAGE=试卷图片
    private String imageUrl;        // 试卷图片地址（IMAGE）
    private String answerKey;       // 图片试卷答案 1:A,2:B
    private Integer questionCount;  // 题目数量（IMAGE）
    private Integer passScore;      // 合格分
    private Integer status;         // 1启用 0停用
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
