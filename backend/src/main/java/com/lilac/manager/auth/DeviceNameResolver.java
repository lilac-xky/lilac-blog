package com.lilac.manager.auth;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.useragent.UserAgent;
import cn.hutool.http.useragent.UserAgentUtil;

/**
 * 设备名解析器
 */
public final class DeviceNameResolver {

    /**
     * 展示名的最大长度，与 user_device.deviceName 列宽对齐
     */
    private static final int MAX_LENGTH = 100;

    private DeviceNameResolver() {
    }

    /**
     * 解析 User-Agent 为可读设备名
     *
     * @param userAgent 原始 User-Agent，可为空
     * @return 可读设备名，解析失败时返回「未知设备」
     */
    public static String resolve(String userAgent) {
        if (StrUtil.isBlank(userAgent)) {
            return "未知设备";
        }
        try {
            UserAgent ua = UserAgentUtil.parse(userAgent);
            String os = resolveOsName(ua);
            String browser = resolveBrowserName(ua);
            String name;
            if (StrUtil.isNotBlank(os) && StrUtil.isNotBlank(browser)) {
                name = os + " · " + browser;
            } else if (StrUtil.isNotBlank(os)) {
                name = os;
            } else if (StrUtil.isNotBlank(browser)) {
                name = browser;
            } else {
                name = "未知设备";
            }
            return truncate(name);
        } catch (Exception e) {
            // UA 格式千奇百怪，解析失败不能让登录流程挂掉
            return "未知设备";
        }
    }

    /**
     * 从解析结果里取一个友好的系统名
     *
     * @param ua 已解析的 UserAgent
     * @return 系统名
     */
    private static String resolveOsName(UserAgent ua) {
        if (ua.getPlatform() != null && StrUtil.isNotBlank(ua.getPlatform().getName())) {
            String platform = ua.getPlatform().getName();
            // Hutool 对 Windows 会返回 "Windows 10 or Windows Server 2016" 这类长串，
            // 但 UA 无法区分 Win10/Win11，统一归为 Windows 更诚实
            if (platform.startsWith("Windows")) {
                return "Windows";
            }
            if ("Mac".equalsIgnoreCase(platform)) {
                return "macOS";
            }
            return platform;
        }
        if (ua.getOs() != null && StrUtil.isNotBlank(ua.getOs().getName())) {
            return ua.getOs().getName();
        }
        // 手机 UA 常见能识别出移动端但识别不出具体系统的情况
        return ua.isMobile() ? "手机" : null;
    }

    /**
     * 从解析结果里取一个友好的浏览器名
     *
     * @param ua 已解析的 UserAgent
     * @return 浏览器名，拿不到返回 null
     */
    private static String resolveBrowserName(UserAgent ua) {
        if (ua.getBrowser() == null || StrUtil.isBlank(ua.getBrowser().getName())) {
            return null;
        }
        String name = ua.getBrowser().getName();
        if ("MSEdge".equalsIgnoreCase(name) || "Edge".equalsIgnoreCase(name)) {
            return "Edge";
        }
        return name;
    }

    /**
     * 收紧长度，保证不超过数据库列宽
     *
     * @param value 原始值
     * @return 截断后的值
     */
    private static String truncate(String value) {
        if (value.length() <= MAX_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_LENGTH - 3) + "...";
    }
}
