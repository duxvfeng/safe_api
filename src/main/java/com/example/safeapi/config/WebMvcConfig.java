package com.example.safeapi.config;

import com.example.safeapi.interceptor.AntiBrushInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {
    
    private final AntiBrushInterceptor antiBrushInterceptor;
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(antiBrushInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/test/signature",
                        "/api/sign/**",
                        "/api/health",
                        "/error"
                );
    }
}