package com.zkx.fsrsvocab.config.security.jwt;

import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT认证过滤器
 * <p>
 * 在每次HTTP请求时执行JWT令牌的解析和验证:
 * <ol>
 * <li>从Authorization请求头中提取Bearer令牌</li>
 * <li>验证令牌签名和有效期</li>
 * <li>验证密码版本号是否匹配（密码重置后旧令牌失效）</li>
 * <li>将用户信息写入Spring Security上下文</li>
 * <li>验证失败时不抛出异常,由统一异常处理器返回JSON错误响应</li>
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final SysUserMapper userMapper;
    private final com.zkx.fsrsvocab.modules.auth.service.TokenBlacklistService tokenBlacklistService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.length() > 7
                && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = auth.substring(7).trim();

            // 如果Token在黑名单中，直接拒绝
            String jti = tokenProvider.getJti(token);
            if (tokenBlacklistService.isBlacklisted(jti)) {
                filterChain.doFilter(request, response);
                return;
            }

            tokenProvider.parse(token).ifPresent(principal -> {
                // 验证密码版本号：如果令牌中的版本号与数据库中的不匹配，则拒绝认证
                SysUser user = userMapper.selectById(principal.getUserId());
                if (user != null && user.getPasswordVersion() != null
                        && user.getPasswordVersion().equals(principal.getPasswordVersion())) {

                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            principal, null, null);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
                // 如果版本号不匹配，不设置认证信息，令牌失效
            });
        }

        filterChain.doFilter(request, response);
    }
}
