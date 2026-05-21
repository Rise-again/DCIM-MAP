# Architecture

```text
Browser
  -> React + TypeScript Admin Web
      -> API Adapter
          -> Mock Mode: redacted demo data
          -> Real Mode: Node.js / Express BFF
              -> Existing backend safe read APIs
```

## 核心原则

- 前端只访问 `/api/*`，不直接保存真实后端密钥。
- Mock 模式用于 HR 演示稳定性。
- Real 模式先从健康检查开始，逐步扩展真实管理接口。
- 对外统一使用 ContentOps / UGC / 内容运营后台口径。

