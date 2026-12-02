package com.lilac.domain.dto.user;

import lombok.Data;

/**
 * 设备免密登录请求
 */
@Data
public class DeviceLoginRequest {

    /**
     * 设备凭证原文（仅保存在客户端本地）
     */
    private String deviceToken;
}
