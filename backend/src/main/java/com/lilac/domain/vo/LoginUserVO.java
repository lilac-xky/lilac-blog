package com.lilac.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 登录用户视图
 */
@Data
public class LoginUserVO {
    private Long id;

    /**
     * 用户名
     */
    private String userAccount;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 昵称
     */
    private String username;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 角色(admin管理,user普通用户)
     */
    private String role;

    /**
     * 角色id
     */
    private Long roleId;

    /**
     * 1正常，0异常
     */
    private Integer status;

    /**
     * token
     */
    private String token;

    /**
     * 权限列表
     */
    private List<String> permissions;

    /**
     * 角色列表
     */
    private List<String> roles;

    /**
     * 设备免密凭证原文
     * 仅在登录成功时下发一次，客户端存本地；后续可凭它免密登录。
     * 其他接口（如 /user/me）不会返回该字段
     */
    private String deviceToken;
}
