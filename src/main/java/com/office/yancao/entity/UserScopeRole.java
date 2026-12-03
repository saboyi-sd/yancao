package com.office.yancao.entity;

import lombok.Data;

import java.time.LocalDate;

@Data
public class UserScopeRole {
    private Long id;
    private Long userId;
    private String roleCode;
    private String scopeType;
    private Long scopeId;
    private Integer isActive;
    private LocalDate startDate;
    private LocalDate endDate;
}
