package com.genshin.irminsul.config;

import com.genshin.irminsul.common.SessionAttributes;
import com.genshin.irminsul.dto.account.AccountResponse;
import com.genshin.irminsul.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Web 请求配置 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 平台账号业务，用于识别设备会话
    private final AccountService accountService;

    /**
     * 构造请求配置
     *
     * @param accountService 平台账号业务
     */
    public WebConfig(AccountService accountService) {
        this.accountService = accountService;
    }

    /**
     * 为账号相关接口注册设备会话识别
     *
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AccountSessionInterceptor(accountService)).addPathPatterns("/api/account/**");
    }

    // 设备会话识别：公开接口跳过校验，其余接口校验令牌并写入当前账号标识
    private static final class AccountSessionInterceptor implements HandlerInterceptor {

        // 平台账号业务
        private final AccountService accountService;

        // 构造设备会话识别拦截器
        private AccountSessionInterceptor(AccountService accountService) {
            this.accountService = accountService;
        }

        // 在进入控制器前校验设备会话
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
                return true;
            }
            String path = request.getRequestURI();
            String contextPath = request.getContextPath();
            if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
                path = path.substring(contextPath.length());
            }
            if ("POST".equalsIgnoreCase(request.getMethod())
                    && ("/api/account".equals(path) || "/api/account/sync".equals(path))) {
                return true;
            }
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            AccountResponse account = accountService.authenticate(authorization);
            request.setAttribute(SessionAttributes.ACCOUNT_ID, account.getAccountId());
            return true;
        }
    }
}
