package com.fruittrade.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 注册请求。 */
@Data
public class RegisterDTO {

    @NotBlank(message = "账号不能为空")
    @Size(max = 64, message = "账号过长")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6~64 位之间")
    private String password;

    private String realName;
    private String phone;
    private String email;

    /** 注册角色：USER / MERCHANT（缺省 USER） */
    private String role;

    /** 商家注册时的店铺名称（role=MERCHANT 必填） */
    private String merchantName;

    /** 营业执照号（商家注册选填） */
    private String licenseNo;
}
