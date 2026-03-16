package com.zkx.fsrsvocab.modules.system.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据库健康检查控制器
 * <p>
 * 提供数据库连接健康检查接口，用于监控数据库可用性
 */
@Tag(name = "health-controller", description = "系统健康检查")
@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class DbHealthController {

    private final JdbcTemplate jdbcTemplate;

    @Operation(
        summary = "数据库健康检查",
        description = "检查数据库连接是否正常，通过执行 SELECT 1 查询验证数据库可用性。\n\n" +
                      "**返回值**:\n" +
                      "- OK: 数据库连接正常，查询成功\n" +
                      "- BAD: 数据库连接异常或查询失败\n\n" +
                      "**用途**:\n" +
                      "- 用于监控系统的数据库连接检查\n" +
                      "- 用于故障诊断和告警\n" +
                      "- 部署后验证数据库配置是否正确\n\n" +
                      "**注意**: 此接口会实际执行数据库查询，频繁调用可能影响性能"
    )
    @GetMapping("/db")
    public ApiResponse<String> db() {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        return ApiResponse.ok(one != null && one == 1 ? "OK" : "BAD");
    }
}
