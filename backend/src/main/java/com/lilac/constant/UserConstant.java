package com.lilac.constant;

/**
 * 用户常量
 */
public interface UserConstant {

    String USER_LOGIN_STATE = "user_login";

    String ADMIN_LOGIN_STATE = "admin_login";

    String USER_DEFAULT_NAME = "用户";

    String USER_DEFAULT_ROLE = "user";

    String ADMIN_ROLE = "admin";

    String USER_ROLE = "user";

    // 超级管理员角色标识
    String SUPER_ROLE = "super-admin";

    /**
     * 用户注册验证码缓存key
     */
    String USER_REGISTER_CODE_KEY = "user:register:code:";

    /**
     * 用户注册限制缓存key
     */
    String USER_REGISTER_LIMIT_KEY = "user:register:limit:";

    /**
     * 用户注册验证码缓存时间
     */
    long USER_REGISTER_CODE_TTL = 5L;

    /**
     * 用户注册错误次数缓存key
     */
    String USER_REGISTER_CODE_ERROR_KEY = "user:register:error:";

    /**
     * 用户重置密码验证码缓存key
     */
    String USER_RESET_CODE_KEY = "user:reset:code:";

    /**
     * 用户重置密码限制缓存key
     */
    String USER_RESET_LIMIT_KEY = "user:reset:limit:";

    /**
     * 用户重置密码验证码缓存时间
     */
    long USER_RESET_CODE_TTL = 5L;

    /**
     * 用户重置密码错误次数缓存key
     */
    String USER_RESET_CODE_ERROR_KEY = "user:reset:error:";

    /**
     * 用户修改邮箱限制缓存key
     */
    String USER_CHANGE_EMAIL_LIMIT_KEY = "user:change:email:limit:";

    /**
     * 用户修改邮箱验证码缓存key
     */
    String USER_CHANGE_EMAIL_CODE_KEY = "user:change:email:code:";

    /**
     * 用户修改邮箱验证码缓存时间
     */
    long USER_CHANGE_EMAIL_CODE_TTL = 5L;

    /**
     * 用户修改邮箱错误次数缓存key
     */
    String USER_CHANGE_EMAIL_CODE_ERROR_KEY = "user:change:email:error:";

    /**
     * 用户修改邮箱错误次数缓存时间
     */
    long USER_CHANGE_EMAIL_CODE_ERROR_TTL = 5L;

    /**
     * 用户修改邮箱-原邮箱验证码缓存key
     */
    String USER_CHANGE_EMAIL_OLD_CODE_KEY = "user:change:email:old:code:";

    /**
     * 用户修改邮箱-原邮箱验证码错误次数缓存key
     */
    String USER_CHANGE_EMAIL_OLD_CODE_ERROR_KEY = "user:change:email:old:error:";

    /**
     * 用户修改邮箱-原邮箱验证码发送限流缓存key
     */
    String USER_CHANGE_EMAIL_OLD_LIMIT_KEY = "user:change:email:old:limit:";

    /**
     * 用户修改邮箱-原邮箱验证码缓存时间
     */
    long USER_CHANGE_EMAIL_OLD_CODE_TTL = 5L;

    /**
     * 用户修改邮箱-身份验证通过凭证缓存key
     */
    String USER_CHANGE_EMAIL_TICKET_KEY = "user:change:email:ticket:";

    /**
     * 用户修改邮箱-身份验证通过凭证有效期（分钟）
     */
    long USER_CHANGE_EMAIL_TICKET_TTL = 5L;

    /**
     * 「记住我」登录的 token 有效期：30 天
     */
    long USER_REMEMBER_TIMEOUT = 2592000L;

    /**
     * 未勾选「记住我」的 token 有效期：12 小时
     */
    long USER_SESSION_TIMEOUT = 43200L;

    /**
     * Token-Session 中记录是否勾选「记住我」的键
     */
    String REMEMBER_ME_STATE = "remember_me";

    /**
     * 管理端 token 有效期：12 小时
     */
    long ADMIN_SESSION_TIMEOUT = 43200L;

    /**
     * 登录验证码缓存key
     * 用于「邮箱验证码免密登录」，与找回密码的验证码分开，避免互相覆盖
     */
    String USER_LOGIN_CODE_KEY = "user:login:code:";

    /**
     * 登录验证码错误次数缓存key
     */
    String USER_LOGIN_CODE_ERROR_KEY = "user:login:error:";

    /**
     * 登录验证码发送限流缓存key
     */
    String USER_LOGIN_LIMIT_KEY = "user:login:limit:";

    /**
     * 登录验证码有效期（分钟）
     * 比找回密码更短：登录场景要求时效性更高，降低验证码被旁路的窗口
     */
    long USER_LOGIN_CODE_TTL = 5L;

    /**
     * 设备免密凭证有效期：90 天
     * 比「记住我」更长，因为它的目的就是让常用设备彻底不再输密码
     */
    long USER_DEVICE_TOKEN_TTL = 7776000L;

    /**
     * 单账号最多保留的设备凭证数
     * 超出后淘汰最早的一条，防止凭证无限累积
     */
    int USER_DEVICE_MAX_COUNT = 4;

    /**
     * 前端传递设备凭证原文的请求头
     * 用途：设备列表接口据此标注「本机」，不参与任何鉴权
     */
    String DEVICE_TOKEN_HEADER = "X-Device-Token";

    /**
     * user_device.deviceName 的列宽（varchar(100)）
     * 截断必须严格按这个长度收口，否则 User-Agent 会撑爆插入
     */
    int DEVICE_NAME_MAX_LENGTH = 100;
}
