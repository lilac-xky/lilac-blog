package com.lilac.manager.auth.anotation;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.strategy.SaAnnotationStrategy;
import cn.dev33.satoken.strategy.SaStrategy;
import com.lilac.manager.auth.SaTokenRenewInterceptor;
import com.lilac.manager.auth.StpKit;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置类
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer{

    @Resource
    private SaTokenRenewInterceptor saTokenRenewInterceptor;

    /**
     * 注册 Sa-Token 拦截器，打开注解式鉴权功能
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 管理端拦截器：只校验 /admin/** 的路由
        registry.addInterceptor(new SaInterceptor(handle -> {
            // 过滤 OPTIONS
            if (SaHolder.getRequest().getMethod().equals("OPTIONS")) return;
            // 对于 /admin/** 路径，强制校验 admin 登录
            SaRouter.match("/admin/**")
                    .notMatch("/admin/login", "/admin/logout")
                    .check(r -> StpKit.ADMIN.checkLogin());
            // 对于 /user/** 路径，强制校验 user 登录
            // sendLoginCode / loginByCode 是免密登录入口，必须放行，否则未登录用户拿不到验证码也登不进来
            SaRouter.match("/user/**")
                    .notMatch("/user/login", "/user/register", "/user/sendCode", "/user/sendResetCode", "/user/resetPassword")
                    .notMatch("/user/sendLoginCode", "/user/loginByCode", "/user/loginByDevice")
                    .notMatch("file/upload")
                    .check(r -> StpKit.USER.checkLogin());
            // 对于 /note/** 路径，碎片全部私有，任何接口都要求 user 登录；
            // 后台的 /note/list/page/admin 走 admin 会话，由 @SaAdminPermission 注解自行校验，这里排除
            SaRouter.match("/note/**")
                    .notMatch("/note/list/page/admin")
                    .check(r -> StpKit.USER.checkLogin());
        })).addPathPatterns("/**");

        // 无感续期拦截器：注册在鉴权拦截器之后，只对可能已登录的受保护路由生效，
        // 公开接口（登录/注册/找回密码/登出）不参与续期，避免刷新掉刚被销毁的 token
        registry.addInterceptor(saTokenRenewInterceptor)
                .addPathPatterns("/user/**", "/admin/**", "/note/**")
                .excludePathPatterns(
                        "/user/login", "/user/logout", "/user/register",
                        "/user/sendCode", "/user/sendResetCode", "/user/resetPassword",
                        "/user/sendLoginCode", "/user/loginByCode", "/user/loginByDevice",
                        "/admin/login", "/admin/logout");
    }

    @PostConstruct
    public void rewriteSaStrategy() {
        // 重写Sa-Token的注解处理器，增加注解合并功能 
        SaAnnotationStrategy.instance.getAnnotation = AnnotatedElementUtils::getMergedAnnotation;
        // 重写权限匹配算法，支持管理员的 "*" 通配符
        SaStrategy.instance.hasElement = (list, element) -> {
            // 如果权限列表中包含 *，则代表拥有所有权限
            if (list.contains("*")) {
                return true;
            }
            // 否则执行标准匹配
            return list.contains(element);
        };
    }
}