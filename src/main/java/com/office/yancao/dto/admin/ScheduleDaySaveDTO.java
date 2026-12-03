package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.time.LocalDate;

/**
 * 单日排班保存参数。
 */
@Data
public class ScheduleDaySaveDTO {

    @NotNull(message = "排班日期不能为空")
    private LocalDate date;

    @NotBlank(message = "甲班班次不能为空")
    @Pattern(regexp = "DAY|MID", message = "甲班班次只能为DAY或MID")
    private String jiaShift;

    @NotBlank(message = "乙班班次不能为空")
    @Pattern(regexp = "DAY|MID", message = "乙班班次只能为DAY或MID")
    private String yiShift;

    private Boolean jiaManual;

    private Boolean yiManual;
}
