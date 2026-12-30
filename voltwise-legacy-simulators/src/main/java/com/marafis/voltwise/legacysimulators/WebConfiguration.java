package com.marafis.voltwise.legacysimulators;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {

    private final FaultInjectionInterceptor faultInjectionInterceptor;

    public WebConfiguration(FaultInjectionInterceptor faultInjectionInterceptor) {
        this.faultInjectionInterceptor = faultInjectionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(faultInjectionInterceptor);
    }
}
