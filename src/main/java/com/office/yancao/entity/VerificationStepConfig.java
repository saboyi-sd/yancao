package com.office.yancao.entity;

import lombok.Data;

@Data
public class VerificationStepConfig {
    private String stepCode;
    private String stepName;
    private Integer stepOrder;
    private String requiredRoleCode;
    private String scopeType;
    private Integer status;
}
