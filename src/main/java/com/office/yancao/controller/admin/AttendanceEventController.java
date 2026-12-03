package com.office.yancao.controller.admin;

import com.github.pagehelper.PageInfo;
import com.office.yancao.dto.admin.AttendanceEventQueryDTO;
import com.office.yancao.dto.admin.AttendanceEventSaveDTO;
import com.office.yancao.dto.admin.AttendanceEventBatchSaveDTO;
import com.office.yancao.entity.admin.AttendanceEvent;
import com.office.yancao.service.admin.AttendanceEventService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/attendance/events")
@RequiredArgsConstructor
@Validated
public class AttendanceEventController {

    private final AttendanceEventService attendanceEventService;

    @GetMapping
    public Result<PageInfo<AttendanceEvent>> query(AttendanceEventQueryDTO query) {
        return Result.success(attendanceEventService.query(query));
    }

    @PostMapping
    public Result<AttendanceEvent> create(@Valid @RequestBody AttendanceEventSaveDTO request) {
        return Result.success(attendanceEventService.create(request));
    }

    @PostMapping("/batch")
    public Result<Integer> batchCreate(
            @Valid @RequestBody AttendanceEventBatchSaveDTO request) {
        return Result.success(attendanceEventService.batchCreate(request));
    }

    @PutMapping("/{id}")
    public Result<AttendanceEvent> update(@PathVariable Long id,
                                          @Valid @RequestBody AttendanceEventSaveDTO request) {
        return Result.success(attendanceEventService.update(id, request));
    }

    @PostMapping("/{id}/void")
    public Result<Boolean> voidEvent(@PathVariable Long id) {
        return Result.success(attendanceEventService.voidEvent(id));
    }
}
