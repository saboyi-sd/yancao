package com.office.yancao.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理后台人员更新参数。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserUpdateDTO extends UserCreateDTO {
    private Long id;
    private Integer status;
}
