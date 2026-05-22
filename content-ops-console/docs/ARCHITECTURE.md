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
- 前端 API Adapter 由 `VITE_API_MODE=mock|real` 控制；Mock 模式直接使用本地脱敏数据，Real 模式才访问 BFF。
- Mock 模式用于 HR 演示稳定性，且是默认模式。
- Real 模式先从健康检查开始：BFF 代理真实后端 `/health`，失败时降级返回，不影响前端演示。
- 对外统一使用 ContentOps / UGC / 内容运营后台口径。
