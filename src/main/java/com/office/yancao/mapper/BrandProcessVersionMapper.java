package com.office.yancao.mapper;

import com.office.yancao.entity.BrandProcessVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 牌号工艺版本Mapper接口
 */
@Mapper
public interface BrandProcessVersionMapper {

    /**
     * 插入一条记录
     * @param record 记录对象
     * @return 影响行数
     */
    int insert(BrandProcessVersion record);

    /**
     * 更新一条记录
     * @param record 记录对象
     * @return 影响行数
     */
    int update(BrandProcessVersion record);

    /**
     * 根据ID删除一条记录
     * @param id 主键ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 根据ID查询一条记录
     * @param id 主键ID
     * @return 记录对象
     */
    BrandProcessVersion selectById(@Param("id") Long id);

    /**
     * 根据牌号查询所有记录
     * @param brand 牌号
     * @return 记录列表
     */
    List<BrandProcessVersion> selectByBrand(@Param("brand") String brand);

    /**
     * 查询所有记录
     * @return 记录列表
     */
    List<BrandProcessVersion> selectAll();

    /**
     * 查询所有启用的记录
     * @return 记录列表
     */
    List<BrandProcessVersion> selectAllEnabled();

    /**
     * 根据生效批次序号查询记录
     * @param effectiveBatchIndex 生效批次序号
     * @return 记录对象
     */
    BrandProcessVersion selectByBatchIndex(@Param("effectiveBatchNo") String effectiveBatchNo, @Param("effectiveBatchIndex") Integer effectiveBatchIndex);

    BrandProcessVersion selectEffectiveVersion(@Param("brand") String brand, @Param("effectiveBatchIndex") Integer effectiveBatchIndex);

}
