package com.zkx.fsrsvocab.modules.ws.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标准化 ERROR 负载。
 *
 * 说明：requestId/ts 在 WsEnvelope 中也有，此处保留便于客户端将 ERROR 作为独立负载处理。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WsErrorPayload {

    private String errorCode;
    private String message;
    private String requestId;
    private Long ts;
}
