package com.office.yancao.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class VerificationApproveDTO {
    @NotBlank
    private String batchId;
    @NotBlank
    private String segment;
    @NotBlank
    private String stepCode;
    @NotBlank
    private String account;
    @NotBlank
    private String password;
    @NotNull
    private Integer expectedVersion;
    private String remark;
}
