package com.office.yancao.mapper;

import com.office.yancao.entity.ExamAnswerRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExamAnswerRecordMapper {

    @Insert("INSERT INTO exam_answer_record(paper_id, level, user_id, answers, score, correct, total, passed) "
            + "VALUES(#{paperId}, #{level}, #{userId}, #{answers}, #{score}, #{correct}, #{total}, #{passed})")
    int insert(ExamAnswerRecord record);
}
