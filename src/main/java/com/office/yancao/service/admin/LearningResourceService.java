package com.office.yancao.service.admin;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.admin.LearningResourceQueryDTO;
import com.office.yancao.dto.admin.LearningResourceSaveDTO;
import com.office.yancao.dto.admin.ResourceListByTypeDTO;
import com.office.yancao.entity.User;
import com.office.yancao.entity.admin.LearningResource;
import com.office.yancao.mapper.admin.LearningResourceMapper;
import com.office.yancao.mapper.UserMapper;
import com.office.yancao.untils.BusinessException;
import com.office.yancao.untils.CurrentUserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

@Service
public class LearningResourceService {

    private final LearningResourceMapper resourceMapper;
    private final UserMapper userMapper;

    public LearningResourceService(LearningResourceMapper resourceMapper, UserMapper userMapper) {
        this.resourceMapper = resourceMapper;
        this.userMapper = userMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(LearningResourceSaveDTO resourceDTO) {
        requireAdmin();
        LearningResource resource = toEntity(resourceDTO);
        validateResource(resource);
        resourceMapper.insert(resource);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, LearningResourceSaveDTO resourceDTO) {
        requireAdmin();
        LearningResource existing = resourceMapper.selectById(id);
        if (existing == null) {
            throw new com.office.yancao.untils.BusinessException(404, "学习内容不存在");
        }

        LearningResource resource = toEntity(resourceDTO);
        resource.setId(id);
        validateResource(resource);
        if (resourceMapper.update(resource) == 0) {
            throw new com.office.yancao.untils.BusinessException(404, "学习内容不存在");
        }
    }

    public LearningResource getById(Long id) {
        LearningResource resource = resourceMapper.selectById(id);
        if (resource == null) {
            throw new com.office.yancao.untils.BusinessException(404, "学习内容不存在");
        }
        return resource;
    }

    public PageInfo<LearningResource> page(LearningResourceQueryDTO learningResourceQueryDTO) {
        PageHelper.startPage(learningResourceQueryDTO.getPageNum(), learningResourceQueryDTO.getPageSize());
        List<LearningResource> learningResources = resourceMapper.selectPage(learningResourceQueryDTO);
        return new PageInfo<>(learningResources);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        requireAdmin();
        if (status == null || (status != 0 && status != 1)) {
            throw new com.office.yancao.untils.BusinessException(400, "发布状态只能是0或1");
        }
        if (resourceMapper.updateStatus(id, status) == 0) {
            throw new com.office.yancao.untils.BusinessException(404, "学习内容不存在");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteResource(Long id) {
        requireAdmin();
        if (resourceMapper.deleteById(id) == 0) {
            throw new com.office.yancao.untils.BusinessException(404, "学习内容不存在");
        }
    }

    public List<ResourceListByTypeDTO> getResourceList(Long id) {
        return resourceMapper.getResourceList(id);
    }

    private LearningResource toEntity(LearningResourceSaveDTO dto) {
        LearningResource resource = new LearningResource();
        resource.setCategoryId(dto.getCategoryId());
        resource.setTitle(dto.getTitle() == null ? null : dto.getTitle().trim());
        resource.setResourceType(dto.getResourceType());
        resource.setCoverUrl(dto.getCoverUrl());
        resource.setContent(dto.getContent());
        resource.setFileUrl(dto.getFileUrl());
        resource.setDuration(dto.getDuration() == null ? 0 : dto.getDuration());
        resource.setStatus(dto.getStatus());
        return resource;
    }

    private void validateResource(LearningResource resource) {
        if (resource.getCategoryId() == null) {
            throw new com.office.yancao.untils.BusinessException(400, "学习分类不能为空");
        }
        if (!StringUtils.hasText(resource.getTitle())) {
            throw new com.office.yancao.untils.BusinessException(400, "学习标题不能为空");
        }
        if (!Arrays.asList("VIDEO", "PDF", "TEXT").contains(resource.getResourceType())) {
            throw new com.office.yancao.untils.BusinessException(400, "资源类型不正确");
        }
        if ("TEXT".equals(resource.getResourceType()) && !StringUtils.hasText(resource.getContent())) {
            throw new com.office.yancao.untils.BusinessException(400, "图文内容不能为空");
        }
        if (!"TEXT".equals(resource.getResourceType()) && !StringUtils.hasText(resource.getFileUrl())) {
            throw new com.office.yancao.untils.BusinessException(400, "请上传学习文件");
        }
    }

    private void requireAdmin() {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.getUsersById(userId);
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(403, "仅管理员可以维护学习内容");
        }
    }
}
