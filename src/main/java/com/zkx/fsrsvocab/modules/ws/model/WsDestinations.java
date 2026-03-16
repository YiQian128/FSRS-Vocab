package com.zkx.fsrsvocab.modules.ws.model;

/**
 * 后端使用的 STOMP 目标集中定义。
 */
public final class WsDestinations {

    private WsDestinations() {}

    /**
     * 服务端 -> 客户端用户队列，用于通用事件（Batch 1）。
     * 客户端订阅：/user/queue/events
     */
    public static final String USER_QUEUE_EVENTS = "/queue/events";

    /**
     * 服务端 -> 客户端用户队列，用于命令回复（尽量按会话）。
     * 客户端订阅：/user/queue/reply
     *
     * 约定（Batch 6A）：ERROR/PARAM_ERROR/NOT_IMPLEMENTED/ACK 必须发往 reply，不得发往 events；
     * 广播式领域事件继续发往 {@link #USER_QUEUE_EVENTS}。
     */
    public static final String USER_QUEUE_REPLY = "/queue/reply";
}
