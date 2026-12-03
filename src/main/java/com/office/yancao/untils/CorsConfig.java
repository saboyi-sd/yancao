package com.office.yancao.untils;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")        // 拦截所有 /api/ 开头的请求
                .allowedOriginPatterns("http://localhost:5173",
                        "http://localhost:8085",
                        "http://172.20.10.2:8081",
                        "http://127.0.0.1", // 允许前端域名
                        "http://localhost:8081",   // 👈 加上你的 Nginx 端口
                        "http://127.0.0.1:8081")    // 👈 以防万一用 127.0.0.1 访问
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)       // 允许携带 cookie
                .maxAge(3600);                // 预检请求缓存 1 小时
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/userInfo/login",
                        "/api/user/login",
                        "/api/user/register",
                        "/api/health",
                        "/api/health/**"
                );
    }
}
