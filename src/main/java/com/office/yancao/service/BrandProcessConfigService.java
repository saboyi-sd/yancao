package com.office.yancao.service;

import com.office.yancao.entity.BrandProcessConfig;
import com.office.yancao.entity.BrandProcessVersion;
import com.office.yancao.entity.TobaccoGrade;
import com.office.yancao.mapper.BrandProcessConfigMapper;
import com.office.yancao.mapper.BrandProcessVersionMapper;
import com.office.yancao.mapper.TobaccoGradeMapper;
import com.office.yancao.untils.BatchNoUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 牌号工艺配置服务
 */
@Service
public class BrandProcessConfigService {

    @Resource
    private BrandProcessConfigMapper mapper;

    @Resource
    private BrandProcessVersionMapper brandProcessVersionMapper;

    @Resource
    private TobaccoGradeMapper tobaccoGradeMapper;

    /**
     * 新增牌号工艺配置
     * @param config 牌号工艺配置对象
     * @return 影响行数
     */
    @Transactional
    public int add(BrandProcessConfig config) {
        int number = BatchNoUtils.toBatchIndex(config.getEffectiveBatchNo());
        config.setEffectiveBatchIndex(number);
        config.setStatus(1);
        return mapper.insert(config);
    }

    /**
     * 更新牌号工艺配置
     * @param config 牌号工艺配置对象
     * @return 影响行数
     */
    @Transactional
    public int update(BrandProcessConfig config) {
        return mapper.update(config);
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
     * 根据ID查询牌号工艺配置
     * @param id 主键ID
     * @return 牌号工艺配置对象
     */
    public BrandProcessConfig getById(Long id) {
        return mapper.selectById(id);
    }

    /**
     * 根据牌号查询所有牌号工艺配置
     * @param brand 牌号
     * @return 牌号工艺配置列表
     */
    public List<BrandProcessConfig> getByBrand(String brand) {
        return mapper.selectByBrand(brand);
    }

    /**
     * 查询所有牌号工艺配置
     * @return 牌号工艺配置列表
     */
    public List<BrandProcessConfig> getAll() {
        return mapper.selectAll();
    }

    /**
     * 查询所有启用的牌号工艺配置
     * @return 牌号工艺配置列表
     */
    public List<BrandProcessConfig> getAllEnabled() {
        return mapper.selectAllEnabled();
    }

    public Map<String, String > getBrandVersion(String batchNo){

        if (batchNo != null && !batchNo.trim().isEmpty()) {
            BatchNoUtils.BatchInfo batchInfo = BatchNoUtils.parse(batchNo);
            // 先查询BrandProcessConfig
            Map<String, String> map = new HashMap<>();
            BrandProcessConfig config = mapper.selectByBatchIndex(batchNo, batchInfo.getBatchIndex());
            if (config != null) {
               map.put("materialCode", config.getMaterialCode());
               map.put("flavorCode", config.getFlavorCode());
               map.put("materialRatio", config.getMaterialRatio().toString());
               map.put("flavorRatio", config.getFlavorRatio().toString());
            } else {
                // 如果没有找到配置，查询BrandProcessVersion
                TobaccoGrade byBatchNumber = tobaccoGradeMapper.findByBatchNumber(batchInfo.getPrefix());
                if (byBatchNumber == null) {
                    return map;
                }
                BrandProcessVersion version = brandProcessVersionMapper.selectEffectiveVersion(
                        byBatchNumber.getGradeName(),
                        batchInfo.getBatchIndex()
                );
                if (version == null) {
                    return map;
                }
                map.put("materialCode", version.getMaterialCode());
                map.put("flavorCode", version.getFlavorCode());
                map.put("materialRatio", version.getMaterialRatio().toString());
                map.put("flavorRatio", version.getFlavorRatio().toString());
            }
            return map;
        }
        return null;
    }
}
