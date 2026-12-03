package com.office.yancao.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TobaccoGradeDTO {
    private Long id;
    private String gradeName;
    private String batchNumber;
    private String weight;
    private List<String> lineCodes = new ArrayList<>();
}
