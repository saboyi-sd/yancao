package com.office.yancao.mapper;

import com.office.yancao.entity.BrandProcessConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 牌号工艺配置Mapper接口
 */
@Mapper
public interface BrandProcessConfigMapper {

    /**
     * 插入一条记录
     * @param record 记录对象
     * @return 影响行数
     */
    int insert(BrandProcessConfig record);

    /**
     * 更新一条记录
     * @param record 记录对象
     * @return 影响行数
     */
    int update(BrandProcessConfig record);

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
    BrandProcessConfig selectById(@Param("id") Long id);

    /**
     * 根据牌号查询所有记录
     * @param brand 牌号
     * @return 记录列表
     */
    List<BrandProcessConfig> selectByBrand(@Param("brand") String brand);

    /**
     * 查询所有记录
     * @return 记录列表
     */
    List<BrandProcessConfig> selectAll();

    /**
     * 查询所有启用的记录
     * @return 记录列表
     */
    List<BrandProcessConfig> selectAllEnabled();

    /**
     * 根据生效批次序号查询记录
     * @return 记录对象
     */
    BrandProcessConfig selectByBatchIndex(@Param("effectiveBatchNo") String effectiveBatchNo, @Param("effectiveBatchIndex") Integer effectiveBatchIndex);
}
