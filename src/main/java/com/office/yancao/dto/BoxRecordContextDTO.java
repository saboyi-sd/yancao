package com.office.yancao.dto;

import com.office.yancao.entity.DailyShiftRecord;
import lombok.Data;

@Data
public class BoxRecordContextDTO {
    private DailyShiftRecord current;
    private DailyShiftRecord inventory;
}
