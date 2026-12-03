package com.office.yancao.dto;

import lombok.Data;

@Data
public class OrgOptionDTO {
    private Long id;
    private String orgName;
    private String orgType;
    private Long parentId;
}
