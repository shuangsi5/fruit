package com.fruittrade.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 登录 / 当前用户信息 VO。 */
@Data
public class UserVO {

    private Long userId;

    /** 账号ID：平台用户列表按 id 展示（与 userId 同值） ~~~ */
    private Long id;

    private String username;
    private String role;
    private Long merchantId;
    private String realName;

    /** 手机号：平台账号管理列表展示 ~~~ */
    private String phone;

    private String avatar;
    private Integer status;

    /** 注册时间 ~~~ */
    private LocalDateTime createTime;

    private String token;
}
