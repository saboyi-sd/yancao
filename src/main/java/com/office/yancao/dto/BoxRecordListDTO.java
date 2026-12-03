package com.office.yancao.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class BoxRecordListDTO {
    private Long id;
    private LocalDate recordDate;
    private String classes;
    private Integer productionBox;
    private Integer productionBoard;
    private Integer usedBox;
    private Integer usedBoard;
    private Integer surplusBox;
    private Integer surplusBoard;
    private Integer yesterdaySurplusBox;
    private Integer yesterdaySurplusBoard;
    private Long createdId;
    private String createdName;
    private LocalDateTime createdTime;
}
