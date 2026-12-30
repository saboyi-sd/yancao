package com.office.yancao.dto;

import lombok.Data;

import java.util.Map;

// 图片试卷交卷：answers 为 {"1":"A","2":"B"}
@Data
public class ExamPaperSubmitDTO {
    private Long paperId;
    private Map<String, String> answers;
}
