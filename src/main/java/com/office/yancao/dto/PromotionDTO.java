package com.office.yancao.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
public class PromotionDTO {

    private Long id;
    private String title;
    private String content;
    private String text;
    private String coverImage;
    private String type;
    private Integer imageCount;
    private Integer createdBy;
    private Integer isBanner;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
