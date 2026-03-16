package com.zkx.fsrsvocab.modules.system.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 应用健康检查控制器
 * <p>
 * 提供基础的应用健康检查接口，用于监控系统和负载均衡器
 */
@Tag(name = "health-controller", description = "系统健康检查")
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Operation(
        summary = "应用健康检查",
        description = "检查应用是否正常运行。\n\n" +
                      "**返回值**:\n" +
                      "- OK: 应用健康，进程正常响应\n\n" +
                      "**用途**:\n" +
                      "- 用于负载均衡器的健康检查（如 Nginx、HAProxy）\n" +
                      "- 用于监控系统的存活探测（如 Kubernetes liveness probe）\n" +
                      "- 用于服务发现和注册中心的健康检查\n" +
                      "- 快速验证应用是否启动成功\n\n" +
                      "**检查范围**:\n" +
                      "- 此接口仅验证应用进程是否响应\n" +
                      "- 不检查数据库连接\n" +
                      "- 不检查外部依赖服务\n" +
                      "- 响应速度快，适合高频调用\n\n" +
                      "**注意**: \n" +
                      "- 如需检查数据库连接，请使用 /api/health/db 接口（建议仅内网/鉴权访问）\n" +
                      "- 此接口无需认证，任何人都可以访问\n" +
                      "- 建议负载均衡器每 5-10 秒调用一次"
    )
    @GetMapping
    public ApiResponse<String> health() {
        return ApiResponse.ok("OK");
    }
}
