package com.office.yancao.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class BoxRecordDetailDTO extends BoxRecordListDTO {
    private List<UsageItem> productionBoxDetails;
    private List<UsageItem> boxUsageDetails;
    private List<UsageItem> boardUsageDetails;
}
