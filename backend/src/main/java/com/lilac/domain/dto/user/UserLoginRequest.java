package com.lilac.domain.dto.user;

import lombok.Data;

/**
 * 登录请求
 */
@Data
public class UserLoginRequest {

    /**
     * 账号
     */
    private String account;

    /**
     * 密码
     */
    private String password;

    /**
     * 是否记住我：true 表示长期免登录，false 表示关闭浏览器即失效
     */
    private Boolean rememberMe;
}
