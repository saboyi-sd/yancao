package com.office.yancao.dto;

import com.office.yancao.entity.admin.TobaccoInventory;
import lombok.Data;

@Data
public class TobaccoInventoryContextDTO {
    private TobaccoInventory current;
    private TobaccoInventory inventory;
}
