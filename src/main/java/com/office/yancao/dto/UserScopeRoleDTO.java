package com.office.yancao.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class UserScopeRoleDTO {
    private Long id;
    @NotNull
    private Long userId;
    @NotBlank
    private String roleCode;
    @NotBlank
    private String scopeType;
    @NotNull
    private Long scopeId;
    private Boolean active;
    private LocalDate startDate;
    private LocalDate endDate;
}
