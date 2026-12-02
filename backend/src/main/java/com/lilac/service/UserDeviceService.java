package com.lilac.service;

import com.lilac.domain.entity.User;
import com.lilac.domain.vo.UserDeviceVO;

import java.util.List;

/**
 * 设备免密登录服务
 * 职责：签发 / 校验 / 吊销长期设备凭证，让常用设备免去每次输入密码
 *
 * 注意：本服务只负责凭证本身，不负责建立登录会话。
 * 会话建立统一由 UserService 完成，避免与 UserService 形成循环依赖。
 */
public interface UserDeviceService {

    /**
     * 为指定用户签发设备凭证
     * 同一设备重复登录会复用已有记录，不会产生重复条目
     * 副作用：写入或更新凭证记录，并清理超出上限的旧记录
     *
     * @param userId     用户 id
     * @param deviceName 设备展示名
     * @param existToken 客户端本地已有的凭证原文，可为 null
     * @return 凭证原文
     */
    String issueDeviceToken(Long userId, String deviceName, String existToken);

    /**
     * 校验设备凭证并解析出对应账号
     * 副作用：校验通过时更新该凭证的最近使用时间
     *
     * @param deviceToken 凭证原文
     * @return 凭证对应的用户，凭证无效时抛异常
     */
    User resolveDeviceUser(String deviceToken);

    /**
     * 吊销指定凭证
     * 副作用：把该凭证记录标记为已删除
     *
     * @param deviceToken 凭证原文
     * @return 吊销结果
     */
    boolean revoke(String deviceToken);

    /**
     * 列出指定用户当前有效的设备凭证
     * 供「登录设备管理」展示，不返回任何凭证原文
     *
     * @param userId          用户 id
     * @param currentTokenHash 当前请求所用凭证的摘要，用于标记「本机」
     * @return 设备列表，按最近使用时间倒序
     */
    List<UserDeviceVO> listDevices(Long userId, String currentTokenHash);

    /**
     * 按记录 id 移除指定设备
     * 副作用：逻辑删除该记录，对应设备立即失去免密能力
     * 不允许移除当前正在使用的设备
     *
     * @param userId           用户 id（用于归属校验，防止删除他人设备）
     * @param deviceId         设备记录 id
     * @param currentTokenHash 当前请求凭证的摘要，用于识别本机
     * @return 是否移除成功
     */
    boolean removeDevice(Long userId, Long deviceId, String currentTokenHash);

    /**
     * 计算凭证原文对应的摘要
     * 供上层判断「哪条记录属于当前这台设备」
     *
     * @param rawToken 凭证原文
     * @return SHA-256 摘要
     */
    String hashOf(String rawToken);
}
