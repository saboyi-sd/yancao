package com.office.yancao.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PromotionQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String keyword;
    private Integer isBanner;
}
