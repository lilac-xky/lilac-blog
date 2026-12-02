package com.lilac.domain.vo;

import lombok.Data;

import java.util.Date;

/**
 * 已登录设备视图
 * 用于「登录设备管理」：让用户看到哪些设备还保持着免密登录，并能逐个移除
 * 安全约定：不返回 tokenHash，也不返回凭证原文，避免凭证经此接口二次泄露
 */
@Data
public class UserDeviceVO {

    /**
     * 设备记录 id（移除时用）
     */
    private Long id;

    /**
     * 设备展示名（来自 User-Agent）
     */
    private String deviceName;

    /**
     * 最近使用时间
     */
    private Date lastUsedTime;

    /**
     * 过期时间
     */
    private Date expireTime;

    /**
     * 首次绑定时间
     */
    private Date createTime;

    /**
     * 是否为当前发起请求的这台设备
     */
    private Boolean current;
}
