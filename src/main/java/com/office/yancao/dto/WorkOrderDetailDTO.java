package com.office.yancao.dto;

import com.office.yancao.entity.ShiftHandover;
import com.office.yancao.entity.WorkOrder;
import com.office.yancao.entity.WorkOrderTask;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class WorkOrderDetailDTO {
    private WorkOrder order;
    private List<WorkOrderTask> tasks = new ArrayList<>();
    private ShiftHandover pendingHandover;
    private boolean canInitiateHandover;
    private boolean canConfirmHandover;
    private boolean readOnly;
    private String currentTeamCode;
    private String currentShiftType;
}
