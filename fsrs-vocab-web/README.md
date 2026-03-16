# FSRS Vocab Web

前端工程基于 Vite、TypeScript 和 Lit。
当前版本取消游客模式，除登录、注册、发送验证码、重置密码和健康检查外，业务功能都要求先登录。

## 快速开始

```bash
npm install
npm run dev
```

生产构建与预览：

```bash
npm run build
npm run preview
```

## 环境变量

复制 `.env.example` 为 `.env` 后按需修改：

- `VITE_API_BASE_URL`：REST API 基地址，默认 `http://localhost:8080`
- `VITE_WS_URL`：WebSocket 端点，默认 `http://localhost:8080/ws`
- `VITE_BUILD_MODE`：构建模式标识
- `VITE_WS_QUERY_TOKEN`：是否允许通过 `ws?token=...` 传递 token

## 与后端联调

1. 启动后端，默认 `http://localhost:8080`
2. 配置前端 `.env` 中的 `VITE_API_BASE_URL` 与 `VITE_WS_URL`
3. 运行 `npm run dev`
4. 首次进入首页后，通过认证弹窗登录或注册
5. 登录成功后前端会继续拉取：
   - `GET /api/auth/me`
   - `GET /api/user/settings`
   - `GET /api/wordbook/list`
   - WebSocket `/ws`，并订阅 `/user/queue/events` 与 `/user/queue/reply`

## REST 响应约定

所有 REST 接口都返回统一结构：

```json
{ "code": 0, "message": "OK", "data": {} }
```

- `code === 0` 表示业务成功
- 业务错误可能仍返回 HTTP 200
- 401、403 或认证失效业务码会清空本地会话并返回首页

## WebSocket 约定

- 端点：`/ws`（SockJS + STOMP）
- 发送：`/app/command`
- 订阅：`/user/queue/events`、`/user/queue/reply`
- STOMP CONNECT 需要携带有效 token；未认证连接会被服务端拒绝

## 目录

```text
fsrs-vocab-web/
  src/
    components/
    pages/
    services/
    state/
    styles/
    utils/
    app-root.ts
    main.ts
    router.ts
    routes.ts
    schemas.ts
    types.ts
  public/
  index.html
  package.json
  tsconfig.json
  vite.config.ts
```
