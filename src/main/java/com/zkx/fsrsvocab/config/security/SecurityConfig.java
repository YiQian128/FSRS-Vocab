package com.zkx.fsrsvocab.config.security;

import com.zkx.fsrsvocab.config.AppProperties;
import com.zkx.fsrsvocab.config.security.jwt.JsonAccessDeniedHandler;
import com.zkx.fsrsvocab.config.security.jwt.JsonAuthenticationEntryPoint;
import com.zkx.fsrsvocab.config.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JsonAuthenticationEntryPoint authenticationEntryPoint;
    private final JsonAccessDeniedHandler accessDeniedHandler;
    private final AppProperties appProperties;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(registry -> {
                    registry.requestMatchers("/error", "/error/**").permitAll();

                    if (appProperties.getSwagger().isEnabled()) {
                        registry.requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll();
                    }

                    // SockJS/STOMP 握手仍需放行，真正认证发生在 CONNECT 帧。
                    registry.requestMatchers("/ws/**").permitAll();

                    registry.requestMatchers(HttpMethod.GET, "/api/health", "/api/health/").permitAll();
                    registry.requestMatchers(HttpMethod.POST,
                            "/api/auth/email/code",
                            "/api/auth/register",
                            "/api/auth/login",
                            "/api/auth/password/reset").permitAll();

                    registry.anyRequest().authenticated();
                })
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable);

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
