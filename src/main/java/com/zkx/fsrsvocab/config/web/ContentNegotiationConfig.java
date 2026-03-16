package com.zkx.fsrsvocab.config.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.accept.ContentNegotiationStrategy;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

/**
 * 内容协商配置：避免用 application/javascript 写 JSON 响应导致无可用 Converter。
 * <p>
 * 原因：SockJS / 部分 XHR 会带 Accept: application/javascript，
 * Spring 会按此类型写响应，但未注册对应 HttpMessageConverter，触发
 * HttpMessageNotWritableException（LinkedHashMap / ApiResponse 无法序列化）。
 * <p>
 * 做法：在协商结果中把 application/javascript、text/javascript 视为 application/json，
 * 保证 API 与错误响应始终用 JSON 写出。
 */
@Configuration
public class ContentNegotiationConfig implements WebMvcConfigurer {

    @Override
    public void configureContentNegotiation(@org.springframework.lang.NonNull ContentNegotiationConfigurer configurer) {
        ContentNegotiationStrategy headerStrategy = new HeaderContentNegotiationStrategy();
        ContentNegotiationStrategy jsonFallbackStrategy = new JsonFallbackContentNegotiationStrategy(headerStrategy);
        configurer.strategies(List.of(jsonFallbackStrategy));
    }

    /**
     * 在默认协商结果基础上，将 application/javascript、text/javascript 替换为 application/json，
     * 以便使用 MappingJackson2HttpMessageConverter 写响应。
     */
    private static final class JsonFallbackContentNegotiationStrategy implements ContentNegotiationStrategy {

        private final ContentNegotiationStrategy delegate;

        JsonFallbackContentNegotiationStrategy(ContentNegotiationStrategy delegate) {
            this.delegate = delegate;
        }

        @Override
        @NonNull
        @SuppressWarnings("null")
        public List<MediaType> resolveMediaTypes(@NonNull NativeWebRequest webRequest)
                throws org.springframework.web.HttpMediaTypeNotAcceptableException {
            List<MediaType> resolved = delegate.resolveMediaTypes(webRequest);
            if (resolved == null || resolved.isEmpty()) {
                return List.of();
            }
            List<MediaType> out = new ArrayList<>();
            for (MediaType mt : resolved) {
                if (MediaType.APPLICATION_JSON.isCompatibleWith(mt)) {
                    out.add(mt);
                } else if (isJavascriptMediaType(mt)) {
                    out.add(MediaType.APPLICATION_JSON);
                } else {
                    out.add(mt);
                }
            }
            return out;
        }

        private static boolean isJavascriptMediaType(MediaType mt) {
            if (mt == null) return false;
            String subtype = mt.getSubtype();
            return "javascript".equalsIgnoreCase(subtype) || "ecmascript".equalsIgnoreCase(subtype);
        }
    }
}
