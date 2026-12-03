package com.office.yancao.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class    UserFullInfoDTO {

    /* ===== 用户基本信息 ===== */
    private Long userId;
    private String username;
    private String phone;
    private String employeeId;
    private String role;
    private String department;
    private LocalDate birthday;

    /* ===== 班级信息 ===== */
    private Long classId;
    private String className;
    private String classRole;


    /* ===== 管理组信息 ===== */
    private Long groupId;
    private String groupName;
    private String groupRole;

    /* 党支部 */
    private Long partyId;
    private String partyName;
    private String partyRole;
    private Long partyGroupId;
    private String partyGroupName;
    private String partyGroupRole;

    /* ===== 工段信息 ===== */
    private Long sectionId;
    private String sectionName;

    /* ===== 岗位信息 ===== */
    private String line;
    private Long postId;
    private String postName;
    private Long supportId;
    private String supportName;
    private String supportLine;
    private String position;
    private String supportPosition;
    private String mangerName;

}
