package com.zkx.fsrsvocab.config.web;

import com.zkx.fsrsvocab.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CorsConfig：HTTP CORS 跨域配置。
 * <p>
 * 安全策略：
 * <ul>
 * <li>允许的域名通过配置项 app.cors.allowed-origin-patterns 控制</li>
 * <li>开发环境默认允许 localhost，生产环境必须显式配置具体域名</li>
 * <li>禁止使用 "*" 通配符，防止 CSRF 攻击风险</li>
 * </ul>
 */
@Configuration
@RequiredArgsConstructor
@SuppressWarnings("null")
public class CorsConfig implements WebMvcConfigurer {

    /**
     * 允许的跨域来源模式（逗号分隔）。
     * <p>
     * 配置示例：
     * - 开发环境: http://localhost:*,http://127.0.0.1:*
     * - 生产环境: https://your-domain.com,https://www.your-domain.com
     */
    private final AppProperties appProperties;

    @Override
    public void addCorsMappings(@org.springframework.lang.NonNull CorsRegistry registry) {
        String[] allowedOriginPatterns = appProperties.getCors()
                .getAllowedOriginPatterns()
                .toArray(String[]::new);
        registry.addMapping("/**")
                .allowedOriginPatterns(allowedOriginPatterns)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
