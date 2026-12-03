package com.office.yancao.controller.admin;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.admin.LearningResourceQueryDTO;
import com.office.yancao.dto.admin.LearningResourceSaveDTO;
import com.office.yancao.dto.admin.ResourceListByTypeDTO;
import com.office.yancao.entity.admin.LearningResource;
import com.office.yancao.service.admin.LearningResourceService;
import com.office.yancao.untils.Result;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/learning/resource")
public class LearningResourceController {

    private final LearningResourceService resourceService;

    public LearningResourceController(LearningResourceService resourceService) {
        this.resourceService = resourceService;
    }

    /** 新增学习资源 */
    @PostMapping("/save")
    public Result<Void> save(@Valid @RequestBody LearningResourceSaveDTO resource) {
        resourceService.save(resource);
        return Result.success();
    }

    /** 编辑学习资源 */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody LearningResourceSaveDTO resource) {
        resourceService.update(id, resource);
        return Result.success();
    }

    /** 分页查询（后台列表） */
    @GetMapping("/page")
    public Result<PageInfo<LearningResource>> page(LearningResourceQueryDTO learningResourceQueryDTO) {
        return Result.success(resourceService.page(learningResourceQueryDTO));
    }

    /** 获取详情（编辑回显） */
    @GetMapping("/byId")
    public Result<LearningResource> detail(@RequestParam Long id) {
        return Result.success(resourceService.getById(id));
    }

    /** 上架 / 下架 */
    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestParam Long id,
                                     @RequestParam Integer status) {
        resourceService.updateStatus(id, status);
        return Result.success();
    }

    /** 删除学习资源 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteResource(@PathVariable Long id) {
        resourceService.deleteResource(id);
        return Result.success();
    }

    /** 获取详情（编辑回显） */
    @GetMapping("/getByType")
    public Result<List<ResourceListByTypeDTO>> getResourceList(@RequestParam Long id) {
        return Result.success(resourceService.getResourceList(id));
    }
}

