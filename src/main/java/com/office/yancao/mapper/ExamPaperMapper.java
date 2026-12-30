package com.office.yancao.mapper;

import com.office.yancao.entity.ExamPaper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ExamPaperMapper {

    List<ExamPaper> selectList(@Param("level") Integer level, @Param("status") Integer status);

    ExamPaper selectById(@Param("id") Long id);

    /** 某等级下所有启用试卷（逐题卷 + 图片卷） */
    List<ExamPaper> selectByLevel(@Param("level") Integer level);

    /** 某等级指定作答方式的启用试卷 */
    ExamPaper selectByLevelAndType(@Param("level") Integer level, @Param("paperType") String paperType);

    /** 某等级指定作答方式的试卷（不限状态，用于唯一性校验） */
    ExamPaper selectByLevelAndTypeIgnoreStatus(@Param("level") Integer level, @Param("paperType") String paperType);

    int insert(ExamPaper paper);

    int update(ExamPaper paper);

    int deleteById(@Param("id") Long id);
}
