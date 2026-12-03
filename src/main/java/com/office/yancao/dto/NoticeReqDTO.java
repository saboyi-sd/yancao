package com.office.yancao.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

@Getter
@Setter
public class NoticeReqDTO {

    @NotNull(message = "公告ID不能为空")
    private Long  noticeId;
}
