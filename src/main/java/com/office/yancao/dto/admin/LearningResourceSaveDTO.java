package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class LearningResourceSaveDTO {

    @NotNull(message = "学习分类不能为空")
    private Long categoryId;

    @NotBlank(message = "学习标题不能为空")
    @Size(max = 200, message = "学习标题不能超过200个字符")
    private String title;

    @NotBlank(message = "资源类型不能为空")
    @Pattern(regexp = "VIDEO|PDF|TEXT", message = "资源类型只能是 VIDEO、PDF 或 TEXT")
    private String resourceType;

    @Size(max = 500, message = "封面地址不能超过500个字符")
    private String coverUrl;

    private String content;

    @Size(max = 500, message = "文件地址不能超过500个字符")
    private String fileUrl;

    @Min(value = 0, message = "学习时长不能小于0")
    private Integer duration;

    @NotNull(message = "发布状态不能为空")
    @Min(value = 0, message = "发布状态只能是0或1")
    @Max(value = 1, message = "发布状态只能是0或1")
    private Integer status;
}
