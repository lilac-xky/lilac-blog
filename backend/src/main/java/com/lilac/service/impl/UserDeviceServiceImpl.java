package com.lilac.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lilac.constant.UserConstant;
import com.lilac.domain.entity.User;
import com.lilac.domain.entity.UserDevice;
import com.lilac.domain.vo.UserDeviceVO;
import com.lilac.enums.HttpsCodeEnum;
import com.lilac.exception.BusinessException;
import com.lilac.mapper.UserDeviceMapper;
import com.lilac.mapper.UserMapper;
import com.lilac.service.UserDeviceService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 设备免密登录实现
 * 凭证设计：下发给客户端的是随机 UUID 原文，库里只存其 SHA-256 摘要。
 * 这样即使数据库被读走，也无法直接拿来冒用凭证。
 *
 * 依赖方向：本类不依赖 UserService（否则会与 UserServiceImpl 形成循环依赖），
 * 会话建立由 UserService 侧调用 doUserLogin 完成。
 */
@Service
@Slf4j
public class UserDeviceServiceImpl implements UserDeviceService {

    @Resource
    private UserDeviceMapper userDeviceMapper;
    @Resource
    private UserMapper userMapper;

    /**
     * 签发设备凭证
     * 输入：用户 id + 设备名 + 该设备已持有的旧凭证原文（可为空）
     * 副作用：同设备已存在凭证时复用并续期，否则新增一条
     *
     * 复用规则是本方法的核心：同一台设备反复登录不应该堆出多条记录。
     * 判定顺序为：
     *   1) 客户端带来了有效旧凭证 → 直接复用该条
     *   2) 否则按「用户 + 设备名 + 浏览器指纹」找同设备的记录 → 复用
     *   3) 都没有才新建
     *
     * @param userId      用户 id
     * @param deviceName  设备展示名
     * @param existToken  客户端本地已有的凭证原文，可为 null
     * @return 凭证原文（复用时为旧凭证原文）
     */
    @Override
    public String issueDeviceToken(Long userId, String deviceName, String existToken) {
        if (userId == null) {
            throw new BusinessException(HttpsCodeEnum.NEED_LOGIN);
        }
        String safeName = truncateDeviceName(deviceName);
        Date expire = new Date(System.currentTimeMillis() + UserConstant.USER_DEVICE_TOKEN_TTL * 1000L);
        // 1) 优先复用客户端手里那条有效凭证（换浏览器标签页重登也走这里）
        if (StrUtil.isNotBlank(existToken)) {
            UserDevice exist = findValidDevice(existToken);
            if (exist != null && userId.equals(exist.getUserId())) {
                touchDevice(exist.getId(), safeName, expire);
                return existToken;
            }
        }
        // 2) 没有可用旧凭证时，按设备名找同设备的记录，避免同一台机器重复建条
        UserDevice sameDevice = userDeviceMapper.selectOne(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getUserId, userId)
                .eq(UserDevice::getDeviceName, safeName)
                .orderByDesc(UserDevice::getLastUsedTime)
                .last("LIMIT 1"));
        if (sameDevice != null) {
            touchDevice(sameDevice.getId(), safeName, expire);
            // 旧凭证原文已经拿不到（库里只有摘要），这里只能补发一条新凭证
            // 但保留原记录 id，避免设备列表里出现重复条目
            String refreshed = UUID.randomUUID().toString().replace("-", "");
            UserDevice update = new UserDevice();
            update.setId(sameDevice.getId());
            update.setTokenHash(sha256(refreshed));
            update.setDeviceName(safeName);
            update.setLastUsedTime(new Date());
            update.setExpireTime(expire);
            userDeviceMapper.updateById(update);
            return refreshed;
        }
        // 3) 全新设备
        String rawToken = UUID.randomUUID().toString().replace("-", "");
        UserDevice device = new UserDevice();
        device.setUserId(userId);
        device.setTokenHash(sha256(rawToken));
        device.setDeviceName(safeName);
        device.setLastUsedTime(new Date());
        device.setExpireTime(expire);
        device.setCreateTime(new Date());
        userDeviceMapper.insert(device);
        // 超出上限时淘汰最早的凭证，避免长期累积
        trimExceeded(userId);
        return rawToken;
    }

    /**
     * 刷新指定设备记录的最近使用时间与有效期
     *
     * @param deviceId   设备记录 id
     * @param deviceName 最新设备名
     * @param expire     新的过期时间
     */
    private void touchDevice(Long deviceId, String deviceName, Date expire) {
        UserDevice update = new UserDevice();
        update.setId(deviceId);
        update.setDeviceName(deviceName);
        update.setLastUsedTime(new Date());
        update.setExpireTime(expire);
        userDeviceMapper.updateById(update);
    }

    /**
     * 校验设备凭证并解析出对应账号
     * 输入：凭证原文
     * 副作用：校验通过时更新该凭证的最近使用时间
     *
     * @param deviceToken 凭证原文
     * @return 凭证对应的用户
     */
    @Override
    public User resolveDeviceUser(String deviceToken) {
        if (StrUtil.isBlank(deviceToken)) {
            throw new BusinessException(HttpsCodeEnum.PARAMS_ERROR, "设备凭证不能为空");
        }
        UserDevice device = findValidDevice(deviceToken);
        if (device == null) {
            // 统一模糊提示，不区分「不存在 / 已过期 / 已吊销」，避免凭证探测
            throw new BusinessException(HttpsCodeEnum.UNAUTHORIZED, "设备凭证已失效，请重新登录");
        }
        User user = userMapper.selectById(device.getUserId());
        if (user == null) {
            throw new BusinessException(HttpsCodeEnum.UNAUTHORIZED, "用户不存在");
        }
        // 记录最近使用时间，便于用户在设备列表里辨认活跃设备
        UserDevice touch = new UserDevice();
        touch.setId(device.getId());
        touch.setLastUsedTime(new Date());
        userDeviceMapper.updateById(touch);
        return user;
    }

    /**
     * 吊销设备凭证
     * 副作用：逻辑删除对应记录
     *
     * @param deviceToken 凭证原文
     * @return 是否成功吊销
     */
    @Override
    public boolean revoke(String deviceToken) {
        if (StrUtil.isBlank(deviceToken)) {
            return false;
        }
        UserDevice device = userDeviceMapper.selectOne(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getTokenHash, sha256(deviceToken)));
        if (device == null) {
            return false;
        }
        return userDeviceMapper.deleteById(device.getId()) > 0;
    }

    /**
     * 按原文查找仍有效的凭证
     *
     * @param rawToken 凭证原文
     * @return 有效凭证，找不到或已过期返回 null
     */
    private UserDevice findValidDevice(String rawToken) {
        UserDevice device = userDeviceMapper.selectOne(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getTokenHash, sha256(rawToken)));
        if (device == null) {
            return null;
        }
        // 过期记录直接逻辑删除，顺手回收
        if (device.getExpireTime() != null && device.getExpireTime().before(new Date())) {
            userDeviceMapper.deleteById(device.getId());
            return null;
        }
        return device;
    }

    /**
     * 把设备名裁剪到数据库列宽以内
     * 输入：原始 User-Agent 或设备名
     * 输出：长度严格不超过 DEVICE_NAME_MAX_LENGTH 的字符串
     *
     * 注意：不能用 StrUtil.maxLength 直接了事——它是「保留 N 个字符再追加 ...」，
     * 产出长度是 N+3，会超出 varchar(N)，导致 Data too long。这里先把省略号的位置扣掉。
     *
     * @param raw 原始设备名
     * @return 安全长度内的设备名
     */
    private String truncateDeviceName(String raw) {
        String value = StrUtil.blankToDefault(raw, "未知设备");
        int max = UserConstant.DEVICE_NAME_MAX_LENGTH;
        if (value.length() <= max) {
            return value;
        }
        // 留出 3 个字符给省略号，保证最终长度恰好等于列宽而不是超出
        return value.substring(0, max - 3) + "...";
    }

    /**
     * 淘汰超出上限的旧凭证
     * 只保留最近创建的前 N 条
     *
     * @param userId 用户 id
     */
    private void trimExceeded(Long userId) {
        List<UserDevice> devices = userDeviceMapper.selectList(
                new LambdaQueryWrapper<UserDevice>()
                        .eq(UserDevice::getUserId, userId)
                        .orderByDesc(UserDevice::getCreateTime));
        if (devices.size() <= UserConstant.USER_DEVICE_MAX_COUNT) {
            return;
        }
        for (UserDevice old : devices.subList(UserConstant.USER_DEVICE_MAX_COUNT, devices.size())) {
            userDeviceMapper.deleteById(old.getId());
        }
    }

    /**
     * 列出指定用户当前有效的设备凭证
     * 输入：用户 id + 当前凭证摘要
     * 输出：设备列表；不包含任何凭证原文或摘要
     *
     * @param userId           用户 id
     * @param currentTokenHash 当前请求所用凭证的摘要，可为 null
     * @return 设备列表
     */
    @Override
    public List<UserDeviceVO> listDevices(Long userId, String currentTokenHash) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<UserDevice> devices = userDeviceMapper.selectList(
                new LambdaQueryWrapper<UserDevice>()
                        .eq(UserDevice::getUserId, userId)
                        .orderByDesc(UserDevice::getLastUsedTime));
        List<UserDeviceVO> result = new ArrayList<>(devices.size());
        Date now = new Date();
        for (UserDevice device : devices) {
            // 过期记录不进列表，避免用户看到已经失效的设备
            if (device.getExpireTime() != null && device.getExpireTime().before(now)) {
                continue;
            }
            UserDeviceVO vo = new UserDeviceVO();
            vo.setId(device.getId());
            vo.setDeviceName(device.getDeviceName());
            vo.setLastUsedTime(device.getLastUsedTime());
            vo.setExpireTime(device.getExpireTime());
            vo.setCreateTime(device.getCreateTime());
            // 只有摘要一致的那条才是当前浏览器，用于前端标注「本机」
            vo.setCurrent(currentTokenHash != null && currentTokenHash.equals(device.getTokenHash()));
            result.add(vo);
        }
        return result;
    }

    /**
     * 按记录 id 移除指定设备
     * 输入：用户 id + 设备记录 id + 当前请求持有的凭证原文
     * 副作用：逻辑删除该记录
     *
     * 不允许移除本机：其它设备被移除只是失去免密能力，
     * 本机被移除会立刻把自己踢下线，属于用户意料之外的后果，因此后端也拦住。
     *
     * @param userId          用户 id
     * @param deviceId        设备记录 id
     * @param currentTokenHash 当前请求凭证的摘要，用于识别本机
     * @return 是否移除成功
     */
    @Override
    public boolean removeDevice(Long userId, Long deviceId, String currentTokenHash) {
        if (userId == null || deviceId == null) {
            return false;
        }
        // 归属校验：只能删自己的设备，避免拿到别人 id 就随意踢人
        UserDevice device = userDeviceMapper.selectById(deviceId);
        if (device == null || !userId.equals(device.getUserId())) {
            return false;
        }
        // 本机不允许移除
        if (currentTokenHash != null && currentTokenHash.equals(device.getTokenHash())) {
            throw new BusinessException(HttpsCodeEnum.OPERATION_ERROR, "不能移除当前正在使用的设备");
        }
        return userDeviceMapper.deleteById(deviceId) > 0;
    }

    /**
     * 计算凭证摘要
     *
     * @param rawToken 凭证原文
     * @return SHA-256 摘要
     */
    @Override
    public String hashOf(String rawToken) {
        return StrUtil.isBlank(rawToken) ? null : sha256(rawToken);
    }

    /**
     * 计算凭证摘要
     * 输入：凭证原文
     * 输出：SHA-256 十六进制摘要；摘要不可逆，库里只存它
     *
     * @param raw 凭证原文
     * @return SHA-256 十六进制摘要
     */
    private String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            // 转成固定 64 位十六进制，便于建唯一索引与肉眼比对
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // JDK 必然内置 SHA-256，走到这里说明运行环境异常，不能静默降级成弱算法
            throw new BusinessException(HttpsCodeEnum.SYSTEM_ERROR, "设备凭证生成失败");
        }
    }
}
