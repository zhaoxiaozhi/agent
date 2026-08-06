# Spring Boot + LangChain4j 本地 RAG 聊天智能体与 MCP 服务

基于 Java 21、Spring Boot 3.4.4、LangChain4j 1.12.1 和 Ollama 构建，支持：

- 普通 JSON 聊天接口
- SSE 流式聊天接口
- 按 `sessionId` 隔离的多轮会话记忆
- 清除会话记忆
- 本地 `qwen3:8b` 聊天模型
- 本地 `qwen3-embedding:0.6b` 向量模型
- 基于 `ai-agent-app/src/main/resources/docs` 文档的 RAG 问答
- 自定义 UTF-8 Markdown/TXT 文档加载器
- 按段落切分，片段最大 200 字符、重叠 100 字符
- LangChain4j 内存向量存储（不接入第三方数据库）
- 开箱即用的网页聊天界面
- 日志记录大模型请求消息、模型参数、完整输出、Token 用量和异常
- 独立的 `ai-agent-mcp` 天气 MCP 服务（Streamable HTTP）
- 聊天智能体通过 MCP 客户端调用 `query_weather` 工具
- LangChain4j `calculate` 工具精确执行加法和减法（使用 `BigDecimal`）
- LangChain4j 原生 `order-processing` Skill 严格编排订单校验、库存、扣款、邮件和失败回滚
- 订单 Skill 指令存放于 `src/main/resources/skills/order-processing/SKILL.md`，无需写死在 Java 配置中

## 项目结构

```text
ai-agent
├── ai-agent-app   # 聊天智能体、RAG、MCP 客户端，默认端口 8080
└── ai-agent-mcp   # 天气 MCP 服务端，默认端口 8081
```

## 启动

需要安装 JDK 21、Maven 3.9+ 和 Ollama。

先启动 Ollama 并准备模型：

```bash
ollama serve
ollama pull qwen3:8b
ollama pull qwen3-embedding:0.6b
```

确认 Maven 使用 Java 21 后，在第一个终端启动 MCP 服务：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
mvn -pl ai-agent-mcp spring-boot:run
```

再在第二个终端启动聊天应用：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
mvn -pl ai-agent-app spring-boot:run
```

打开 <http://localhost:8080>。

应用启动时会读取 `ai-agent-app/src/main/resources/docs` 打包后的 classpath 文档，切分并调用本地嵌入模型建立内存向量索引。文档或应用重启后会重新建立索引。

每次调用大模型时，控制台会输出带同一个 `requestId` 的请求和响应日志：

```text
[LLM 请求] requestId=..., provider=OLLAMA
model=qwen3:8b, temperature=0.7, ...
messages=[...]

[LLM 响应] requestId=..., provider=OLLAMA
model=qwen3:8b, finishReason=STOP, tokenUsage=input=..., output=..., total=...
output=...
```

## API

普通响应：

```bash
curl -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"user-1","message":"你好，请记住我叫小明"}'
```

流式响应：

```bash
curl -N -X POST http://localhost:8080/api/chat/stream \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"user-1","message":"我叫什么名字？"}'
```

清除记忆：

```bash
curl -X DELETE http://localhost:8080/api/chat/user-1
```

直接验证应用通过 MCP 查询天气：

```bash
curl 'http://localhost:8080/api/weather?date=2026-08-05'
```

也可以通过聊天触发 MCP 工具：

```bash
curl -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"weather-1","message":"请查询 2026-08-05 的天气"}'
```

MCP Streamable HTTP 端点为 `http://localhost:8081/mcp`，工具名为 `query_weather`。当天返回雨天，其他日期返回晴天，日期格式为 `yyyy-MM-dd`。

通过聊天触发数学工具：

```bash
curl -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"math-1","message":"请计算 123.45 加上 67.89 的结果"}'
```

加减法问题不会附加 RAG 文档，模型会调用 `calculate` 工具；日志中可查看 `TOOL_EXECUTION`、工具参数和精确结果。

通过聊天触发订单 Skill：

```bash
curl -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"order-1","message":"请处理订单 ORDER-2001，订单金额 99.90，确认邮箱 buyer@example.com"}'
```

模型会先调用 `activate_skill("order-processing")`，再调用唯一的高层工具 `processOrder`。底层 `OrderTools` 不直接暴露给模型，`processOrder` 在 Java 代码中固定执行：

1. `validateOrder(orderId)`，只允许状态为 `NEW` 的订单
2. `reserveInventory(orderId)`，必须成功
3. 校验金额大于 0 后调用 `chargePayment(orderId, amount)`
4. `sendConfirmationEmail(orderId, email)`
5. 任意步骤失败立即调用 `rollbackOrder(orderId)`，并停止后续操作

控制台中的 `[订单技能]` 日志可用于核对每一步以及失败后的回滚结果。
订单 Skill 的名称、描述和提示词可以直接在 `ai-agent-app/src/main/resources/skills/order-processing/SKILL.md` 中维护，修改后需要重启应用。

## 配置项

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama 服务地址 |
| `OLLAMA_CHAT_MODEL` | `qwen3:8b` | 聊天模型名称 |
| `OLLAMA_EMBEDDING_MODEL` | `qwen3-embedding:0.6b` | 向量模型名称 |
| `RAG_DOCUMENTS_LOCATION` | `classpath*:docs/**/*.*` | 文档资源匹配模式 |
| `RAG_ENABLED` | `true` | 是否在启动时建立 RAG 索引 |
| `RAG_EMBEDDING_BATCH_SIZE` | `8` | 每批发送给 Ollama 的文档片段数 |
| `RAG_MAX_RESULTS` | `10` | 每次检索的最大片段数 |
| `RAG_MIN_SCORE` | `0.3` | 向量相似度最低分数 |
| `MODEL_TEMPERATURE` | `0.7` | 温度参数 |
| `MODEL_TIMEOUT` | `60s` | 请求超时 |
| `MEMORY_MAX_MESSAGES` | `20` | 每个会话保留的最大消息数 |
| `MCP_WEATHER_BASE_URL` | `http://localhost:8081` | 天气 MCP 服务地址 |
| `MCP_WEATHER_ENDPOINT` | `/mcp` | Streamable HTTP 端点 |
| `MCP_CONNECT_TIMEOUT` | `10s` | MCP 连接超时 |
| `MCP_REQUEST_TIMEOUT` | `30s` | MCP 请求超时 |
| `MCP_SERVER_PORT` | `8081` | MCP 子项目监听端口 |

聊天记忆和向量数据都只保存在当前进程内，应用重启后会丢失并重建。

如果要读取项目外的目录，可以覆盖资源模式，例如：

```bash
RAG_DOCUMENTS_LOCATION='file:/绝对路径/docs/**/*.*' mvn -pl ai-agent-app spring-boot:run
```

运行全部测试：

```bash
mvn clean test
```
