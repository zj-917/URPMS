package com.urpms.config;

import com.urpms.auth.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC 配置：把鉴权拦截器挂到 /api/** 上。
 *
 * 放行登录、登出与 /api/public/**；静态资源不在拦截范围内，所以未登录也能打开登录页。
 * 拦截顺序与业务无关，只负责"有没有登录"，具体权限由各 Service 判断。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
/** 注册鉴权拦截器并声明放行路径。 */
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/logout",
                        "/api/public/**");
    }
}
