package com.office.yancao.dto.admin;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AdminWorkOrderQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String batchNo;
    private String brand;
    private String lineCode;
    private String teamCode;
    private String shiftType;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
}
