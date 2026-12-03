package com.office.yancao.entity;

import lombok.Data;
import java.time.LocalDate;

@Data
public class User {
    private Long id;
    private String phone;
    private String username;
    private String password;
    private String role;
    private Integer status;
    private LocalDate birthday; // 生日
    private String support_position;
    private String department;
    private String classes;
    private String line;
    private String section;
    private String position;
    private String party;
    private String member;
    private String supportPosition;
    private Long classId;
    private String classRole;
    private Long groupId;
    private String groupName;
    private String groupRole;
    private Long partyId;
    private String partyRole;
}
