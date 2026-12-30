package com.office.yancao.mapper;

import com.office.yancao.entity.ExamQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ExamQuestionMapper {

    /** 管理端分页查询（配合 PageHelper） */
    List<ExamQuestion> selectPage(@Param("category") String category,
                                  @Param("level") Integer level,
                                  @Param("keyword") String keyword,
                                  @Param("status") Integer status);

    /** 按ID查询 */
    ExamQuestion selectById(@Param("id") Long id);

    /** 每日一练：按日期种子随机抽题 */
    List<ExamQuestion> selectRandom(@Param("seed") Long seed,
                                    @Param("category") String category,
                                    @Param("limit") Integer limit);

    /** 按等级查询整份试卷（按ID升序） */
    List<ExamQuestion> selectByLevel(@Param("level") Integer level);

    /** 某等级题量统计 */
    Integer countByLevel(@Param("level") Integer level);

    /** 所有启用分类 */
    List<String> selectCategories();

    int insert(ExamQuestion question);

    int update(ExamQuestion question);

    int softDelete(@Param("id") Long id);
}
