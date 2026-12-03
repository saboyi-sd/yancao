package com.office.yancao.controller;

import com.office.yancao.entity.BrandProcessConfig;
import com.office.yancao.entity.BrandProcessVersion;
import com.office.yancao.service.BrandProcessConfigService;
import com.office.yancao.service.BrandProcessVersionService;
import com.office.yancao.untils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 牌号工艺版本控制器
 */
@RestController
@RequestMapping("/api/brand-process-config")
public class BrandProcessConfigController {

    @Autowired
    private BrandProcessConfigService brandProcessConfigService;

    /**
     * 获取所有牌号工艺版本列表
     * @return 牌号工艺版本列表
     */
    @GetMapping("/list")
    public Result<List<BrandProcessConfig>> getAll() {
        List<BrandProcessConfig> list = brandProcessConfigService.getAll();
        return Result.success(list);
    }

    /**
     * 根据ID获取牌号工艺版本详情
     * @param id 主键ID
     * @return 牌号工艺版本详情
     */
    @GetMapping("/{id}")
    public Result<BrandProcessConfig> getById(@PathVariable Long id) {
        BrandProcessConfig version = brandProcessConfigService.getById(id);
        if (version != null) {
            return Result.success(version);
        } else {
            return Result.fail(404, "未找到该牌号工艺版本");
        }
    }

    /**
     * 根据牌号获取所有牌号工艺版本
     * @param brand 牌号
     * @return 牌号工艺版本列表
     */
    @GetMapping("/by-brand/{brand}")
    public Result<List<BrandProcessConfig>> getByBrand(@PathVariable String brand) {
        List<BrandProcessConfig> list = brandProcessConfigService.getByBrand(brand);
        return Result.success(list);
    }

    /**
     * 获取所有启用的牌号工艺版本
     * @return 牌号工艺版本列表
     */
    @GetMapping("/list-enabled")
    public Result<List<BrandProcessConfig>> getAllEnabled() {
        List<BrandProcessConfig> list = brandProcessConfigService.getAllEnabled();
        return Result.success(list);
    }


    /**
     * 新增牌号工艺版本
     * @param version 牌号工艺版本对象
     * @return 影响行数
     */
    @PostMapping("/configs")
    public Result<Integer> add(@RequestBody BrandProcessConfig version) {
        int result = brandProcessConfigService.add(version);
        if (result > 0) {
            return Result.success(result);
        } else {
            return Result.fail(500, "新增失败");
        }
    }

    /**
     * 获取所有启用的牌号工艺版本
     * @return 牌号工艺版本列表
     */
    @GetMapping("/getBrandVersion")
    public Result<Map<String, String>> getBrandVersion(@RequestParam String brandId) {
        System.out.println(brandId);
        Map<String, String> brandVersion = brandProcessConfigService.getBrandVersion(brandId);
        return Result.success(brandVersion);
    }

    /**
     * 更新牌号工艺版本
     * @param id 主键ID
     * @param version 牌号工艺版本对象
     * @return 影响行数
     */
    @PutMapping("/{id}")
    public Result<Integer> update(@PathVariable Long id, @RequestBody BrandProcessConfig version) {
        version.setId(id);
        int result = brandProcessConfigService.update(version);
        if (result > 0) {
            return Result.success(result);
        } else {
            return Result.fail(500, "更新失败");
        }
    }

    /**
     * 删除牌号工艺版本
     * @param id 主键ID
     * @return 影响行数
     */
    @DeleteMapping("/{id}")
    public Result<Integer> delete(@PathVariable Long id) {
        int result = brandProcessConfigService.delete(id);
        if (result > 0) {
            return Result.success(result);
        } else {
            return Result.fail(500, "删除失败");
        }
    }
}
