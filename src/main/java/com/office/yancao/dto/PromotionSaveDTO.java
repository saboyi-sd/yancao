package com.office.yancao.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;

@Getter
@Setter
public class PromotionSaveDTO {

    @NotBlank(message = "宣传标题不能为空")
    @Size(max = 255, message = "宣传标题不能超过255个字符")
    private String title;

    @NotBlank(message = "宣传内容不能为空")
    private String content;

    private String text;
    private String coverImage;
    private List<String> coverImages;
    private String type;

    @Min(value = 0, message = "图片数量不能小于0")
    private Integer imageCount;

    private Boolean isBanner;
}
