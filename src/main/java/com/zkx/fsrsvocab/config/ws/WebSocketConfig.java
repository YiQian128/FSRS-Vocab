package com.zkx.fsrsvocab.config.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

/**
 * WebSocket配置
 * <p>
 * 配置STOMP协议的WebSocket消息代理:
 * <ul>
 * <li>端点: /ws (启用SockJS降级支持)</li>
 * <li>应用前缀: /app (客户端发送消息的目标前缀)</li>
 * <li>代理前缀: /topic(广播), /queue(点对点)</li>
 * <li>用户前缀: /user (用于点对点消息)</li>
 * </ul>
 * <p>
 * 安全策略:
 * <ul>
 * <li>HTTP层握手开放,实际认证在STOMP CONNECT阶段执行</li>
 * <li>通过StompAuthChannelInterceptor验证JWT令牌</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@SuppressWarnings("null")
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String WS_ENDPOINT = "/ws";

    private final StompAuthChannelInterceptor stompAuthChannelInterceptor;
    private final WsHandshakeInterceptor wsHandshakeInterceptor;
    private final ObjectMapper objectMapper;

    /**
     * WebSocket握手允许的源模式
     * <p>
     * 配置项: app.ws.allowed-origin-patterns (逗号分隔)
     * 默认值: http://localhost:* (仅允许本地开发)
     */
    private final AppProperties appProperties;

    /**
     * 注册STOMP端点
     * <p>
     * 配置WebSocket握手端点,启用SockJS降级支持,
     * 允许不支持WebSocket的浏览器使用轮询等方式连接
     */
    @Override
    public void registerStompEndpoints(@org.springframework.lang.NonNull StompEndpointRegistry registry) {
        String[] allowedOriginPatterns = appProperties.getWs()
                .getAllowedOriginPatterns()
                .toArray(String[]::new);
        registry.addEndpoint(WS_ENDPOINT)
                .setAllowedOriginPatterns(allowedOriginPatterns)
                .addInterceptors(wsHandshakeInterceptor)
                .withSockJS();
    }

    /**
     * 配置消息代理
     * <p>
     * 设置应用消息前缀和简单消息代理的目标前缀
     */
    @Override
    public void configureMessageBroker(@org.springframework.lang.NonNull MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setUserDestinationPrefix("/user");
    }

    /**
     * 配置客户端入站通道
     * <p>
     * 添加认证拦截器,在STOMP CONNECT阶段验证JWT令牌
     */
    @Override
    public void configureClientInboundChannel(@org.springframework.lang.NonNull ChannelRegistration registration) {
        registration.interceptors(stompAuthChannelInterceptor);
    }

    /**
     * 配置消息转换器
     * <p>
     * 使用Jackson进行JSON序列化和反序列化,
     * 保持与REST API相同的JSON处理配置
     *
     * @return false表示同时保留默认转换器
     */
    @Override
    public boolean configureMessageConverters(
            @org.springframework.lang.NonNull List<MessageConverter> messageConverters) {
        MappingJackson2MessageConverter jacksonConverter = new MappingJackson2MessageConverter();
        jacksonConverter.setObjectMapper(objectMapper);
        jacksonConverter.setContentTypeResolver(message -> MimeTypeUtils.APPLICATION_JSON);
        messageConverters.add(jacksonConverter);

        // 返回false以同时注册默认转换器(对框架内部消息更安全)
        return false;
    }
}
