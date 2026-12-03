package com.office.yancao.dto.admin;

import lombok.Data;

@Data
public class AttendanceTeamDTO {
    private Long teamId;
    private String teamName;
    private String roleCode;
    private String roleName;
    private Boolean canEdit;
}
