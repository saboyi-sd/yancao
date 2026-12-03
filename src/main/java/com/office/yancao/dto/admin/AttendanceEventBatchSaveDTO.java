package com.office.yancao.dto.admin;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class AttendanceEventBatchSaveDTO {

    @NotNull(message = "班组不能为空")
    private Long teamId;

    @Valid
    @NotEmpty(message = "延点离岗记录不能为空")
    private List<AttendanceEventBatchItemDTO> records;
}
