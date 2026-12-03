package com.office.yancao.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;
@Getter
@Setter
public class FaultUpDto {
    @NotNull(message = "异常ID不能为空")
    private Long faultId;
    @NotBlank(message = "目标状态不能为空")
    private String status;
    @Size(max = 1000, message = "处理说明不能超过1000个字符")
    private String repairNotes;
    @Size(max = 3, message = "处理照片最多上传3张")
    private List<String> images;
    @Size(max = 3, message = "处理过程照片最多上传3张")
    private List<String> processImageUrls;
    @Size(max = 3, message = "处理结果照片最多上传3张")
    private List<String> resultImageUrls;
}
