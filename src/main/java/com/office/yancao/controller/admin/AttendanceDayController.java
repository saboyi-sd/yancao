package com.office.yancao.controller.admin;

import com.office.yancao.dto.admin.AttendanceBatchSaveDTO;
import com.office.yancao.dto.admin.AttendanceDayQueryDTO;
import com.office.yancao.dto.admin.AttendanceDaySaveDTO;
import com.office.yancao.dto.admin.AttendanceMemberDTO;
import com.office.yancao.dto.admin.AttendanceMemberAssignmentDTO;
import com.office.yancao.dto.admin.AttendanceTeamDTO;
import com.office.yancao.entity.admin.AttendanceDay;
import com.office.yancao.service.admin.AttendanceDayService;
import com.office.yancao.untils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
@Validated
public class AttendanceDayController {

    private final AttendanceDayService attendanceDayService;

    @GetMapping("/teams")
    public Result<List<AttendanceTeamDTO>> teams() {
        return Result.success(attendanceDayService.teams());
    }

    @GetMapping("/members")
    public Result<List<AttendanceMemberDTO>> members(@RequestParam Long teamId) {
        return Result.success(attendanceDayService.members(teamId));
    }

    @GetMapping("/member-assignments")
    public Result<List<AttendanceMemberAssignmentDTO>> memberAssignments(
            @RequestParam Long teamId) {
        return Result.success(attendanceDayService.memberAssignments(teamId));
    }

    @GetMapping("/days")
    public Result<List<AttendanceDay>> query(AttendanceDayQueryDTO query) {
        return Result.success(attendanceDayService.query(query));
    }

    @GetMapping("/days/{id}")
    public Result<AttendanceDay> detail(@PathVariable Long id) {
        return Result.success(attendanceDayService.getById(id));
    }

    @PostMapping("/days/batch")
    public Result<Integer> batchSave(@Valid @RequestBody AttendanceBatchSaveDTO request) {
        return Result.success(attendanceDayService.batchSave(request));
    }

    @PutMapping("/days/{id}")
    public Result<AttendanceDay> update(@PathVariable Long id,
                                        @Valid @RequestBody AttendanceDaySaveDTO request) {
        return Result.success(attendanceDayService.update(id, request));
    }
}
