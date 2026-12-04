package com.office.yancao.dto.admin;

import lombok.Data;

@Data
public class AttendanceMemberAssignmentDTO {
    private Long assignmentId;
    private Long userId;
    private String userName;
    private String employeeId;
    private String assignmentType;
    private String sectionType;
    private String sectionTypeName;
    private Long sectionId;
    private String sectionName;
    private Long postId;
    private String postName;
    private String lineScope;
    private String lineCode;
}
