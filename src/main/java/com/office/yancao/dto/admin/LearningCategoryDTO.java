package com.office.yancao.dto.admin;

import lombok.Data;

@Data
public class LearningCategoryDTO {

    private Long id;
    private String categoryCode;
    private String categoryName;
    private Integer sort;
}
