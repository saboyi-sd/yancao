package com.office.yancao.service;

import com.office.yancao.dto.ShiftContextDTO;
import com.office.yancao.entity.ShiftDefinition;
import com.office.yancao.entity.admin.ShiftSchedule;
import com.office.yancao.mapper.ShiftDefinitionMapper;
import com.office.yancao.mapper.WorkOrderMapper;
import com.office.yancao.mapper.admin.ShiftScheduleMapper;
import com.office.yancao.untils.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShiftCalendarService {

    private final ShiftDefinitionMapper shiftDefinitionMapper;
    private final ShiftScheduleMapper shiftScheduleMapper;
    private final WorkOrderMapper workOrderMapper;

    @Value("${workshop.shift.reference-date:2026-11-02}")
    private String referenceDateValue;

    @Value("${workshop.shift.reference-day-team:JIA}")
    private String referenceDayTeam;

    public ShiftContextDTO currentShift(LocalDateTime now) {
        List<ShiftDefinition> definitions = shiftDefinitionMapper.selectAll();
        for (ShiftDefinition definition : definitions) {
            LocalDate shiftDate = resolveShiftDate(now, definition);
            if (shiftDate == null) {
                continue;
            }
            ShiftContextDTO context = new ShiftContextDTO();
            context.setShiftDate(shiftDate);
            context.setShiftType(definition.getShiftType());
            context.setShiftName(definition.getShiftName());
            context.setStartTime(definition.getStartTime());
            context.setEndTime(definition.getEndTime());
            context.setTeamCode(resolveTeamCode(shiftDate, definition.getShiftType()));
            context.setTeamOrgId(workOrderMapper.selectTeamOrgIdByCode(context.getTeamCode()));
            return context;
        }
        throw new BusinessException(409, "当前时间没有对应的班次定义，请检查班次配置");
    }

    public ShiftContextDTO currentShift() {
        return currentShift(LocalDateTime.now());
    }

    public ShiftContextDTO nextShift(ShiftContextDTO current) {
        LocalDate date = current.getShiftDate();
        String nextType;
        if ("DAY".equals(current.getShiftType())) {
            nextType = "MID";
        } else {
            nextType = "DAY";
            date = date.plusDays(1);
        }
        ShiftDefinition definition = shiftDefinitionMapper.selectAll().stream()
                .filter(item -> nextType.equals(item.getShiftType()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(409, "未配置下一班次"));
        ShiftContextDTO next = new ShiftContextDTO();
        next.setShiftDate(date);
        next.setShiftType(nextType);
        next.setShiftName(definition.getShiftName());
        next.setStartTime(definition.getStartTime());
        next.setEndTime(definition.getEndTime());
        next.setTeamCode(resolveTeamCode(date, nextType));
        next.setTeamOrgId(workOrderMapper.selectTeamOrgIdByCode(next.getTeamCode()));
        return next;
    }

    private LocalDate resolveShiftDate(LocalDateTime now, ShiftDefinition definition) {
        LocalTime time = now.toLocalTime();
        LocalTime start = definition.getStartTime();
        LocalTime end = definition.getEndTime();
        if (Integer.valueOf(1).equals(definition.getCrossDay())) {
            if (!time.isBefore(start)) {
                return now.toLocalDate();
            }
            if (time.isBefore(end)) {
                return now.toLocalDate().minusDays(1);
            }
            return null;
        }
        if (!time.isBefore(start) && time.isBefore(end)) {
            return now.toLocalDate();
        }
        return null;
    }

    private String resolveTeamCode(LocalDate date, String shiftType) {
        ShiftSchedule schedule = shiftScheduleMapper.selectByDateAndDay(date, shiftType);
        if (schedule != null && schedule.getTeam() != null) {
            return schedule.getTeam();
        }
        LocalDate referenceDate = LocalDate.parse(referenceDateValue);
        long weeks = Math.abs(ChronoUnit.DAYS.between(referenceDate, date)) / 7;
        boolean sameWeek = weeks % 2 == 0;
        String dayTeam = sameWeek ? referenceDayTeam : oppositeTeam(referenceDayTeam);
        if ("DAY".equals(shiftType)) {
            return dayTeam;
        }
        return oppositeTeam(dayTeam);
    }

    private String oppositeTeam(String teamCode) {
        return "JIA".equals(teamCode) ? "YI" : "JIA";
    }
}
