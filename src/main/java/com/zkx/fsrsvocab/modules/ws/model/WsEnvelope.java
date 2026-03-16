package com.zkx.fsrsvocab.modules.ws.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一 WebSocket 消息信封（Batch 1 骨架）。
 *
 * 格式示例：
 * { "type": "STUDY_SYNC", "requestId": "uuid-或客户端生成", "ts": 1760000000000, "payload": {...} }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WsEnvelope<T> {

    private String type;
    private String requestId;
    private Long ts;
    private T payload;

    public static <T> WsEnvelope<T> event(String eventType, String requestId, long ts, T payload) {
        return WsEnvelope.<T>builder()
                .type(eventType)
                .requestId(requestId)
                .ts(ts)
                .payload(payload)
                .build();
    }
}
