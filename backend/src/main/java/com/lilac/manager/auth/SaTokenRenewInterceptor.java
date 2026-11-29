package com.lilac.manager.auth;

import cn.dev33.satoken.stp.StpLogic;
import com.lilac.constant.UserConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Sa-Token 无感续期拦截器
 */
@Component
@Slf4j
public class SaTokenRenewInterceptor implements HandlerInterceptor {

    /**
     * 剩余有效期低于「目标时长 / 该分母」时才触发续期
     */
    private static final long RENEW_THRESHOLD_DIVISOR = 4L;

    /**
     * 拦截器入口：两个账号体系各自独立续期，互不影响
     *
     * @param request  HTTP 请求
     * @param response HTTP 响应
     * @param handler  处理器
     * @return 恒为 true，续期失败不阻断业务
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        renewIfNeeded(StpKit.USER);
        renewIfNeeded(StpKit.ADMIN);
        return true;
    }

    /**
     * 按 Token-Session 中的「记住我」标记决定续期目标时长
     *
     * @param stpLogic 账号体系（ADMIN / USER）
     */
    private void renewIfNeeded(StpLogic stpLogic) {
        try {
            // 一次 Redis 读取即可判定三种无效情形：-1 永不过期、-2 无 token/会话、<=0 已过期
            long remaining = stpLogic.getTokenTimeout();
            if (remaining <= 0) {
                return;
            }
            // 标记只存在于 Token-Session；历史登录态没有该标记，按「不记住我」的更短时长处理
            boolean remember = Boolean.TRUE.equals(
                    stpLogic.getTokenSession().get(UserConstant.REMEMBER_ME_STATE));
            long target = remember
                    ? UserConstant.USER_REMEMBER_TIMEOUT
                    : UserConstant.USER_SESSION_TIMEOUT;
            // 剩余充足则不写 Redis
            if (remaining > target / RENEW_THRESHOLD_DIVISOR) {
                return;
            }
            stpLogic.renewTimeout(target);
        } catch (Exception e) {
            // 会话或终端信息缺失时 renewTimeout 会抛 SaTokenException，不能让它打挂正常业务
            log.debug("token 无感续期跳过：{}", e.getMessage());
        }
    }
}
