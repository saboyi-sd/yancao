package com.office.yancao.dto;


import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class FaultReportDTO {
    private Long id;
    private Long reporterId;
    private String reporterName;
    private Long reporterClassId;
    private String line;
    private String section;
    @NotBlank(message = "异常类型不能为空")
    private String type;
    @NotBlank(message = "异常描述不能为空")
    @Size(max = 255, message = "异常描述不能超过255个字符")
    private String description;
    private String status;
    private String repairNotes;
    private Long durationMinutes;
    private LocalDateTime reportTime;
    private LocalDateTime arrivalTime;
    private LocalDateTime repairTime;
    private Long repairmanId;
    private String repairmanName;
    @Size(max = 3, message = "异常照片最多上传3张")
    private List<String> imageUrls; // 所有初始照片
    private List<String> arrivalImageUrls; // 到场照片
    private List<String> repairImageUrls; // 修复后照片
}
