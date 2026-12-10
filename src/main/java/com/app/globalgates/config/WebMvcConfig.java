package com.app.globalgates.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {
    private final LoginMemberProfileInterceptor loginMemberProfileInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 화면 요청에만 적용 (API·정적 리소스 제외)
        registry.addInterceptor(loginMemberProfileInterceptor)
                .excludePathPatterns("/api/**", "/css/**", "/js/**", "/images/**", "/ws/**", "/error");
    }
}
