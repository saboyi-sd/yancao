package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 等级考试作答记录（含简答题图片/文字作答）
@Data
public class ExamAnswerRecord {
    private Long id;
    private Long paperId;       // 试卷ID
    private Integer level;      // 等级 1~5
    private Long userId;        // 作答人ID
    private String answers;     // 作答内容 JSON
    private Integer score;      // 得分
    private Integer correct;    // 选择题答对数
    private Integer total;      // 参与自动判分的题数
    private Integer passed;     // 是否合格 1/0
    private LocalDateTime createTime;
}
