package com.office.yancao.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TobaccoInventorySaveDTO {
    private LocalDate date;
    private String shift;
    private Long classId;

    private Integer incomingLarge;
    private Integer incomingSmall;
    private Integer dosingLarge;
    private Integer dosingSmall;
    private Integer shellLargePulled;
    private Integer shellSmallPulled;
}
