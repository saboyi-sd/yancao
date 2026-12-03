package com.office.yancao.service;

import com.office.yancao.entity.BrandProcessVersion;
import com.office.yancao.mapper.BrandProcessVersionMapper;
import com.office.yancao.untils.BatchNoUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 牌号工艺版本服务
 */
@Service
public class BrandProcessVersionService {

    @Resource
    private BrandProcessVersionMapper mapper;

    /**
     * 新增牌号工艺版本
     * @param version 牌号工艺版本对象 并启用这个数据库
     * @return 影响行数
     */
    @Transactional
    public int add(BrandProcessVersion version) {
        int number = BatchNoUtils.toBatchIndex(version.getEffectiveBatchNo());
        version.setEffectiveBatchIndex(number);
        version.setStatus(1);
        return mapper.insert(version);
    }

    /**
     * 更新牌号工艺版本
     * @param version 牌号工艺版本对象
     * @return 影响行数
     */
    @Transactional
    public int update(BrandProcessVersion version) {
        return mapper.update(version);
    }

    /**
     * 删除牌号工艺版本
     * @param id 主键ID
     * @return 影响行数
     */
    @Transactional
    public int delete(Long id) {
        return mapper.deleteById(id);
    }

    /**
     * 根据ID查询牌号工艺版本
     * @param id 主键ID
     * @return 牌号工艺版本对象
     */
    public BrandProcessVersion getById(Long id) {
        return mapper.selectById(id);
    }

    /**
     * 根据牌号查询所有牌号工艺版本
     * @param brand 牌号
     * @return 牌号工艺版本列表
     */
    public List<BrandProcessVersion> getByBrand(String brand) {
        return mapper.selectByBrand(brand);
    }

    /**
     * 查询所有牌号工艺版本
     * @return 牌号工艺版本列表
     */
    public List<BrandProcessVersion> getAll() {
        return mapper.selectAllEnabled();
    }

    /**
     * 查询所有启用的牌号工艺版本
     * @return 牌号工艺版本列表
     */
    public List<BrandProcessVersion> getAllEnabled() {
        return mapper.selectAllEnabled();
    }

}
