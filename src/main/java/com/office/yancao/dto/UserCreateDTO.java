package com.office.yancao.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class UserCreateDTO {
    private String username;
    private String phone;
    private String employeeId;
    private String password;
    private LocalDate birthday;

    private Long classId;
    private String classRole;

    private Long groupId;
    private String groupRole;

    private Long sectionId;

    private Long partyId;
    private String partyRole;
    private Long partyGroupId;
    private String partyGroupRole;

    private Long postId;
    private Long supportId;

    private String line;
    private String supportLine;
}
