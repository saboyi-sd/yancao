package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class AdminWorkOrderSaveDTO {
    @NotBlank
    private String batchNo;
    @NotBlank
    private String brand;
    @NotBlank
    private String lineCode;
    @NotNull
    private LocalDate productionDate;
    @NotBlank
    private String shiftType;
    @NotBlank
    private String teamCode;
    private String status;
    private String number;
    private String yield;
    private String remark;
    private String images;
}
