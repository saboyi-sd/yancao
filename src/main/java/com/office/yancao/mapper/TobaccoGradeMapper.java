package com.office.yancao.mapper;

import com.office.yancao.entity.TobaccoGrade;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TobaccoGradeMapper {
    /**
     * 查询所有烟品信息
     */

    List<TobaccoGrade> findAll();

    /**
     * 根据ID查询烟品信息
     */

    TobaccoGrade findById(Long id);

    /**
     * 根据牌号名称查询烟品信息
     */

    List<TobaccoGrade> findByGradeName(String gradeName);

    List<TobaccoGrade> findByLineCode(@Param("lineCode") String lineCode);

    List<String> findLineCodesByGradeId(@Param("gradeId") Long gradeId);

    int deleteLinesByGradeId(@Param("gradeId") Long gradeId);

    int batchInsertGradeLines(@Param("gradeId") Long gradeId,
                              @Param("lineCodes") List<String> lineCodes);

    int countEnabledLine(@Param("lineCode") String lineCode);

    int countByGradeNameExcludingId(@Param("gradeName") String gradeName,
                                    @Param("excludeId") Long excludeId);

    int countGradeLine(@Param("gradeName") String gradeName,
                       @Param("lineCode") String lineCode);

    /**
     * 新增烟品信息
     */
    int insert(TobaccoGrade tobaccoGrade);

    /**
     * 更新烟品信息
     */
    int update(TobaccoGrade tobaccoGrade);

    /**
     * 根据ID删除烟品信息
     */
    int deleteById(Long id);

    /**
     * 根据牌号名称删除烟品信息
     */
    int deleteByGradeName(String gradeName);


//    根据烟叶配方编码查询烟叶的
    TobaccoGrade findByBatchNumber(String batchNumber);
}
