package com.office.yancao.entity;

import lombok.Data;

@Data
public class VerificationSegment {
    private Long id;
    private String segmentCode;
    private String segmentName;
    private Long sectionTypeId;
    private String sectionName;
    private String pagePath;
    private Integer requiredCount;
    private Integer sort;
    private Integer status;
}
