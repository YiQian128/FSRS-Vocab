package com.zkx.fsrsvocab.config.web;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * 提供 AcceptJsonFilter：以最高优先级注册到容器，保证包括 /error 异步转发在内的
 * 所有请求都先改写 Accept 并强制响应 Content-Type 为 application/json，避免写响应失败。
 */
@Configuration
public class AcceptJsonFilterConfig {

    @Bean
    public FilterRegistrationBean<AcceptJsonFilter> acceptJsonFilterRegistration(AcceptJsonFilter acceptJsonFilter) {
        FilterRegistrationBean<AcceptJsonFilter> reg = new FilterRegistrationBean<>(acceptJsonFilter);
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        reg.addUrlPatterns("/*");
        return reg;
    }

    @Bean
    public AcceptJsonFilter acceptJsonFilter() {
        return new AcceptJsonFilter();
    }
}
