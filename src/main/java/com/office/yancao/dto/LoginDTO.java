package com.office.yancao.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginDTO {
    private String account;
    private long userId;
    private String password;
    private String remember;
}
