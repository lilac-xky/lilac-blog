package com.lilac.domain.dto.user;

import lombok.Data;

/**
 * 邮箱验证码登录请求
 */
@Data
public class CodeLoginRequest {

    /**
     * 邮箱（必须是账号已绑定的邮箱）
     */
    private String email;

    /**
     * 邮箱验证码
     */
    private String code;

    /**
     * 是否记住我：true 表示 30 天免登录，false 表示 12 小时
     */
    private Boolean rememberMe;
}
