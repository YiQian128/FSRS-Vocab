package com.zkx.fsrsvocab.config.openapi;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;


@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "FSRS-Vocab API",
                version = "v1",
                description = "FSRS-Vocab 后端接口文档"
        ),

        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "登录接口返回的 accessToken。Authorize 时只粘贴 token 字符串，不要加 Bearer 前缀（界面会自动添加）。"
)
/**
 * OpenApiConfig：应用配置组件（config）。
 * <p>
 * 用于集中声明 Bean、跨域/安全/文档等基础能力，便于审计与维护。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/config/openapi/OpenApiConfig.java`
 */


public class OpenApiConfig {
}
