# PulseOps 项目上下文

> 用途：这是 PulseOps 的长期项目事实基线。未来新建对话时，应先完整阅读本文件，再结合仓库中的真实代码、配置、数据库和运行状态继续工作。
>
> 当前状态：阶段 1 与阶段 2 的主要后端链路已完成；执行查询、demo-worker、TIMEOUT/MISSED/FAILED/ABNORMAL 事故、最低处理数量断言、事故处理/恢复/关闭/审计，以及阶段 3 的第一步 `pulseops-spring-boot-starter` 注解与 AOP 自动 `start -> success/fail` 上报代码和自动化测试已完成，仍需用户在本机完成相关真实 HTTP/MySQL 与 Starter 接入验收。
>
> 交接来源：Codex 任务 `01a01417-7b24-7191-a8c5-6f4313733622`。

## 1. 用户背景与协作原则

用户正在学习 Java 后端，当前主要技术包括 Spring Boot、MyBatis、MySQL、Maven、PageHelper，后续计划学习 Redis、RabbitMQ、Spring AI 与 Agent。PulseOps 既是学习项目，也是面向秋招的主项目候选，目标是在真实业务闭环成立的前提下，逐步形成足以体现工程深度的 Java + Agent 项目。

协作时必须遵守以下原则：

1. 从最小可运行闭环开始，不一次性生成完整大系统。
2. 实现过程中逐步解释 Controller、Service、Mapper、数据库、注解、AOP、状态机和完整调用链。
3. 每个阶段都以“能运行、能解释、能修改、能测试”为完成标准。
4. 先核对仓库、配置、端口、进程、数据库表和接口的真实状态，再诊断或扩展。
5. Redis、RabbitMQ、Agent 只能用于解决已经出现的真实问题，不能为了简历堆砌技术。
6. 不虚构吞吐量、压测结果、故障恢复效果或商业竞争力。
7. 前端以清晰可用为目标，不把主要精力投入复杂视觉和非核心交互。

## 2. 项目名称与最终定位

项目暂定名：**PulseOps**。

最终定位：**跨调度框架的后台任务可观测、业务结果验证与 Agent 恢复平台**。

调度框架与 PulseOps 的职责边界：

- Spring `@Scheduled`、XXL-JOB、PowerJob 等负责“任务何时执行、在哪里执行”。
- PulseOps 负责“任务是否按时开始、是否完成、业务结果是否正确、失败影响什么、如何处理、恢复是否有效”。

PulseOps 不是：

1. 招聘平台；
2. 刷题或在线教育平台；
3. 通用编码 Agent；
4. XXL-JOB、PowerJob、ElasticJob 的替代品；
5. 单纯的任务 CRUD；
6. “错误日志加大模型总结”。

## 3. 产品使用形态与系统边界

最终产品是 B/S Web 平台：

- Spring Boot 服务端；
- Vue 管理控制台；
- MySQL 持久化；
- 被监控业务项目通过 HTTP 或 Java Starter/SDK 向 PulseOps 上报任务执行事件。

浏览器只负责配置、查询、事故处理、Agent 审批和审计。浏览器关闭后，真正持续监控任务的仍然是 PulseOps 后端。

推荐模块：

1. `pulseops-server`：Spring Boot 服务端；
2. `pulseops-web`：Vue 管理控制台；
3. `pulseops-spring-boot-starter`：注解、AOP、自动注册和 HTTP 客户端；
4. `pulseops-demo-worker`：提供正常、失败、超时、漏跑和业务结果异常等演示任务。

## 4. 核心领域概念

### 4.1 身份与定位

- `integrationKey`：识别并鉴权一个接入应用；
- `jobCode`：在应用范围内识别一个具体任务；
- `executionId`：识别任务的某一次执行。

数据库应使用 `(application_id, job_code)` 唯一约束，确保同一应用下相同 `jobCode` 不被重复创建。

### 4.2 任务状态

- `ENABLED`：启用监控；
- `DISABLED`：禁用；
- `PAUSED`：暂停。

### 4.3 执行状态

- `WAITING`：等待执行；
- `RUNNING`：已开始；
- `SUCCESS`：技术执行成功且结果符合预期；
- `FAILED`：明确收到失败上报；
- `TIMEOUT`：已收到开始，但在最大执行时长内没有收到成功或失败；
- `MISSED`：超过预期执行时间与宽限时间仍未收到开始；
- `ABNORMAL`：技术执行成功，但业务数量、金额、成功率或其他结果不符合断言。

### 4.4 事故状态

- `OPEN`：事故已创建；
- `ACKNOWLEDGED`：事故已被确认；
- `PROCESSING`：正在处理；
- `RECOVERED`：已执行恢复并通过验证；
- `CLOSED`：事故关闭。

所有关键状态变更都必须经过 Service 层校验合法流转，不能由 Controller 或 Mapper 直接随意修改。

## 5. 基础 HTTP 接入机制

用户在 PulseOps 中创建应用集成后，平台提供：

- `baseUrl`；
- `integrationKey`。

接入项目应把它们放入环境变量，不能把 Token 提交到 Git。生产环境使用 HTTPS。Token 需要支持哈希保存、撤销和轮换。

基础上报接口：

```http
POST /api/v1/ingest/executions/start
POST /api/v1/ingest/executions/{executionId}/success
POST /api/v1/ingest/executions/{executionId}/fail
Authorization: Bearer <integrationKey>
```

这些请求由被监控项目主动调用 PulseOps 接口。接入者不需要为了上报而在自己的项目中新增 Controller。

## 6. 自动注册与手动创建并存

### 6.1 网页手动创建

用户可以通过网页手动创建任务，适合以下场景：

- Shell 脚本；
- Python 程序；
- Linux Cron；
- 不方便接入 Java Starter 的旧系统。

### 6.2 Spring Boot Starter 自动接入

Spring Boot 用户可引入 `pulseops-spring-boot-starter`，示例：

```java
@PulseMonitoredJob(
    code = "daily-report",
    name = "每日统计报告",
    maxDurationSeconds = 600,
    graceSeconds = 300
)
@Scheduled(cron = "0 0 2 * * ?")
public void generateDailyReport() {
    // 业务逻辑
}
```

Starter 的目标行为：

1. 应用启动时扫描 `@PulseMonitoredJob`；
2. 读取关联的 `@Scheduled` 信息和方法信息；
3. 使用幂等 `PUT` 向 PulseOps 注册或更新任务；
4. 如果相同 `(application_id, job_code)` 已存在，则绑定或更新，不重复创建；
5. 通过 AOP 自动完成 `start -> success/fail` 上报。

配置职责必须分开：

- 注解或代码维护技术事实：`jobCode`、Cron、方法信息、基础时长等；
- 网页维护运营策略：负责人、通知渠道、事故级别、业务阈值、Agent 权限等。

自动注册只是替代手工填表，不替代网页控制台。

### 6.3 接入可靠性原则

PulseOps 不可用时不能阻塞原业务任务，默认采用 fail-open：

- 上报设置短超时；
- 尽量异步执行；
- 失败后允许后续重试；
- 监控故障不能扩大成被监控业务故障。

## 7. 异常判断规则

第一阶段之后逐步实现以下规则：

1. 收到 `start`，但超过任务最大执行时长仍未收到 `success` 或 `fail`，标记为 `TIMEOUT`。
2. 到任务预期时间加宽限时间仍未收到 `start`，标记为 `MISSED`。
3. 收到 `fail`，标记为 `FAILED`。
4. 技术执行成功，但业务数量、金额、成功率、空结果或历史偏差等不满足断言，标记为 `ABNORMAL`。

## 8. 推荐开发路线

### 阶段 1：最小闭环

范围：

- 项目或应用；
- 网页手动创建任务；
- `start/success/fail` 上报；
- 执行记录查询。

技术限制：先只使用 Spring Boot、MyBatis、MySQL。此阶段不使用 Redis、RabbitMQ 或 Agent。

推荐最小闭环：

```text
网页手动创建任务
  -> 获得 integrationKey / jobCode
  -> demo-worker 上报 start
  -> demo-worker 上报 success 或 fail
  -> PulseOps 查询执行记录
```

### 阶段 2：异常与事故

- 超时检测；
- 漏跑检测；
- 自动创建事故；
- 事故状态机；
- 恢复验证。

初期先用 Spring 定时任务扫描，不提前引入复杂中间件。

### 阶段 3：接入体验

- 自定义 `@PulseMonitoredJob`；
- Spring AOP 自动上报；
- Starter 自动配置；
- 应用启动时自动注册；
- 手动任务与自动任务合并。

### 阶段 4：可靠事件链路

在已有业务闭环暴露出相应问题后引入：

- Redis：到期队列、幂等、分布式锁和缓存；
- RabbitMQ：执行事件、事故事件和通知事件；
- 至少一次投递与消费端幂等；
- Outbox 事件表、重试和死信队列；
- 处理重复、乱序、网络中断和上报失败；
- 保证可解释的最终一致性。

### 阶段 5：跨框架与业务结果

- 接入 Spring `@Scheduled`、XXL-JOB、PowerJob；
- 不自行实现分布式 Cron、路由、分片或 MapReduce；
- 支持处理数量、耗时、成功率、金额差异、空结果、历史偏差等业务结果断言；
- 支持任务依赖和故障影响范围分析。

### 阶段 6：Agent 恢复闭环

- 故障事件自动触发 Agent；
- Agent 工具包括：查询任务、执行记录、相似事故、依赖和 Runbook；
- 输出结构化诊断、证据、置信度、恢复计划和验证条件；
- 只允许白名单工具；
- 风险操作必须用户确认；
- 可执行重试、暂停、通知等受控动作；
- 执行后必须重新验证任务状态和业务指标；
- 保存完整 Agent 审计日志。

Agent 的价值不止是总结错误，而是形成“诊断 -> 审批 -> 执行 -> 验证 -> 审计”的闭环。

### 阶段 7：评测与工程质量

- 建立真实故障样例：漏跑、超时、数据库连接失败、重复执行、业务数量异常、上游失败等；
- 评测故障识别、证据引用、工具选择、危险操作拦截、恢复成功率和平均恢复时间；
- 使用 Docker Compose 实现一键运行；
- 编写真实压测报告、故障注入报告和架构取舍文档；
- 所有数据必须来自实际执行，不得虚构吞吐量或测试结论。

## 9. 项目竞争力与诚实边界

相关成熟项目包括 Healthchecks、Uptime Kuma、Sentry、OneUptime、HolmesGPT、Akmatori，以及 Java 调度平台 XXL-JOB、PowerJob、ElasticJob。

因此：

- PulseOps 不是强商业创新产品，不能宣传为无人竞争；
- 如果只是普通监控加 AI 总结，竞争力不足；
- 如果真正实现 Starter、AOP、状态机、幂等、MQ 可靠性、最终一致性、业务结果验证、Agent 审批/执行/验证/审计和系统化评测，它可以成为秋招乃至冲击大厂的合格主项目之一。

差异化重点：

1. 跨调度框架；
2. 不只判断技术成功，还验证业务结果正确性；
3. 以验证为核心的 Agent 恢复闭环。

不应浪费精力的方向：

- 复杂前端；
- 多 Agent 架构；
- 通知渠道大全；
- 自己实现调度器；
- 没有真实测试依据的高并发宣传。

## 10. 下一次对话的推荐起点

下一次不要立即生成全部代码。先与用户一起完成并理解：

1. MVP 产品范围；
2. 第一阶段请求流程；
3. 第一阶段数据库表；
4. 最小 API 清单；
5. 推荐编码顺序与验收标准。

建议先形成第一阶段设计稿，再按最小切片逐步编码。每完成一个切片，都要解释其调用链并做真实验证。

可采用的推荐编码顺序：

```text
数据库表与最小领域模型
  -> DTO / Mapper
  -> Service（业务规则与状态流转）
  -> Response
  -> Controller
  -> demo-worker 调用
  -> 接口与数据库验收
```

运行时请求链路应始终区分于编码顺序：

```text
接入项目或浏览器
  -> Controller
  -> Service
  -> Mapper
  -> MySQL
```

## 11. 未来对话恢复检查清单

未来新对话在开始工作前应：

1. 阅读本文件；
2. 查看仓库目录、Git 状态和现有模块；
3. 检查实际 `pom.xml`、配置文件、数据库脚本和 Java 源码；
4. 确认当前阶段与已经通过的验收项；
5. 确认本次只推进一个清晰、可运行、可测试的小闭环；
6. 不因路线图中列出了 Redis、MQ、Agent 就提前引入它们；
7. 对文档与真实代码不一致之处，以用户确认后的真实仓库状态为准，并及时更新上下文文档。

## 12. 当前交接结论

截至本文创建时：

- PulseOps 的产品定位、系统边界、接入方式、状态模型、阶段路线和竞争力边界已经确定；
- 尚未实现业务代码；
- 下一步应从 MVP 范围、第一阶段请求流程、数据库表、最小 API 和验收标准开始；
- 未经用户继续指示，不应提前搭建完整系统或引入 Redis、RabbitMQ、Agent。

## 13. 2026-08-19 实现进度

本次开始阶段 1 的实际编码，当前选择的第一个小闭环是“创建接入应用”：

1. 新建 `pulseops-server`，采用 Spring Boot 4.1.0、MyBatis Spring Boot Starter 4.0.0；
2. Maven 编译目标为 Java 21，本机使用 Java 25 运行 Maven；
3. 新增 `po_application` 建表脚本；
4. 新增 `POST /api/v1/applications`；
5. 创建应用时生成 `integrationKey`，只在响应中展示一次，数据库只保存 SHA-256 哈希；
6. 已通过 `mvn test`，当前结果为 1 个测试通过、0 个失败；
7. 用户已于 2026-08-19 确认完成 application 开发，并在 Apifox 中跑通真实 HTTP 接口；当前可将“创建接入应用”标记为已完成。
8. 根目录已增加 Maven 聚合 `pom.xml`，打开外层 `pulseops` 即可导入 `pulseops-server` 子模块。

“创建接入应用”的真实联调链路为：

```text
启动 pulseops-server
  -> POST /api/v1/applications
  -> 检查 HTTP 201 与 integrationKey
  -> 检查 po_application 只保存哈希
```

上述真实接口已由用户确认跑通。下一步进入“创建监控任务”小闭环；数据库中是否仅保存哈希仍应在后续数据库验收时保留为一项明确检查，不根据 Apifox 成功自动推断。

### 创建监控任务小闭环

2026-08-19 已写入“创建监控任务”后端代码：

1. 新增 `po_monitored_job` 建表脚本，使用 `(application_id, job_code)` 唯一约束；
2. 新增 `POST /api/v1/applications/{applicationId}/jobs`；
3. 创建时校验接入应用存在、任务编码不重复、Cron 为合法的 Spring 六段表达式；
4. Cron 仅作为预期执行时间保存，用于后续 `MISSED` 判断，不由 PulseOps 代替业务系统执行任务；
5. 新增统一 `ApiException`，业务错误可以返回明确的 400、404 或 409；
6. `mvn test` 已通过，当前共 3 个测试通过、0 个失败；
7. 尚未执行 `02_create_monitored_job_table.sql` 和 Apifox/MySQL 真实联调，因此该小闭环目前只能标记为“代码与单元测试通过”，不能标记为真实接口验收完成。

下一步先完成建表与 Apifox 联调；通过后再进入 `start` 上报与 `po_job_execution` 执行记录小闭环。

## 14. 2026-08-19 秋招学习路线中的 Agent 推进方式

用户明确要求秋招冲刺计划不能只安排 Java 八股，还要包含 Agent 接入和配套视频学习。已形成 `docs/2027秋招大厂冲刺8周逐日学习计划.md`，采用 Java 基本盘与 Agent 实战双主线。

这项安排不改变 PulseOps 原有的业务阶段门槛：

1. 从第 1 周开始在独立 `pulseops-agent` sandbox 学习模型调用、Spring AI、结构化输出和 mock Tool；
2. 在应用、任务、执行、异常和事故数据尚未形成真实闭环前，Agent 不进入业务主链路，也不能执行写操作；
3. 事故闭环成立后，先接入只读诊断工具，从 Service 查询任务、执行、事故和 Runbook 证据；
4. 只读诊断通过后，才增加受控恢复工具；写操作必须经过白名单、用户审批、参数校验、执行后验证和完整审计；
5. MCP 用于标准化暴露和消费工具，不替代 Service 业务规则；MCP Tool 不能直接调用 Mapper；
6. 多 Agent 只作为架构知识学习，不是 8 周必做项。先验证单 Agent 的“诊断 -> 证据 -> 计划 -> 审批 -> 执行 -> 验证 -> 审计”闭环；
7. Agent 质量使用真实故障样例评测，至少覆盖失败、超时、漏跑、重复执行、业务结果异常、非法参数、越权动作和 Prompt 注入，不以主观观感或虚构数字代替评测。

## 15. 2026-08-20 任务 start 上报进度

本次把“任务上报”收窄为第一个可测试小闭环：`POST /api/v1/ingest/executions/start`。当前实现结论如下：

1. 新增 `po_job_execution` 建表脚本，使用独立 UUID `execution_id` 作为后续 `success/fail` 上报的对外标识；
2. 请求头使用 `Authorization: Bearer <integrationKey>`，服务端对明文密钥做 SHA-256 后查询应用，不在数据库中保存或查询明文密钥；
3. 根据鉴权得到的 `application_id` 与请求中的 `jobCode` 联合定位任务，避免一个应用上报另一个应用的同名任务；
4. 只有 `ENABLED` 应用下的 `ENABLED` 任务可以开始上报；
5. 成功后插入一条 `RUNNING` 执行记录，返回 `executionId`、`jobCode`、`status` 和 `startedAt`；
6. `mvn test` 已通过，当前共 5 个测试通过、0 个失败；
7. 目前只完成 `start`，尚未实现 `success/fail`，也未执行 `03_create_job_execution_table.sql` 和真实 HTTP/MySQL 验收，因此不能把任务上报闭环标记为端到端完成；
8. 下一步先完成监控任务前置验收与 `start` 上报真实验收，再使用返回的 `executionId` 开发 `success/fail` 状态流转。

## 16. 2026-08-21 任务 success/fail 上报进度

本次完成执行记录从 `RUNNING` 进入终态的小闭环：

1. 新增 `POST /api/v1/ingest/executions/{executionId}/success`，请求无 Body，将执行状态更新为 `SUCCESS`；
2. 新增 `POST /api/v1/ingest/executions/{executionId}/fail`，请求 Body 使用 `failureMessage`，将执行状态更新为 `FAILED`；
3. 两个接口都先通过 Bearer `integrationKey` 确定 `application_id`，再使用 `(application_id, execution_id)` 查询执行记录，不能操作其他应用的执行记录；
4. Service 只允许 `RUNNING -> SUCCESS` 或 `RUNNING -> FAILED`，已经结束的执行再次上报返回 409；
5. Mapper 更新 SQL 同时带有 `status = 'RUNNING'` 条件，避免并发请求把同一执行记录结束两次；
6. `failureMessage` 必填、去除首尾空格，最长 1000 个字符；
7. 根目录执行 `mvn test` 已通过，共 9 个测试、0 个失败、0 个错误；
8. 用户已确认本机服务重启后完成真实 Apifox/MySQL 验收：两次独立 `start` 分别进入 `SUCCESS` 和 `FAILED`，并检查了结束时间与失败原因；
9. 当前已完成阶段 1 的执行写入链路，下一步实现执行记录查询接口，再由 demo-worker 替代 Apifox 手工模拟上报。

## 17. 2026-08-21 执行记录分页查询进度

本次完成“按监控任务分页查询执行记录”的后端代码：

1. 新增 `GET /api/v1/applications/{applicationId}/jobs/{jobId}/executions`；
2. 查询参数为 `pageNum` 和 `pageSize`，默认分别为 1 和 10，`pageSize` 最大为 100；
3. 查询前校验接入应用存在，并使用 `(application_id, job_id)` 校验任务归属，不能通过其他应用的任务 ID 查询执行记录；
4. 用户决定统一采用 PageHelper 分页；项目引入适配 Spring Boot 4.1.0 的 `pagehelper-spring-boot-starter 4.1.1`，并显式配置 MySQL 方言；
5. Service 在完成应用与任务归属校验后调用 `PageHelper.startPage(pageNum, pageSize)`，并确保下一条 MyBatis 查询就是执行记录列表查询，再使用 `PageInfo<JobExecution>` 获取总条数和总页数；
6. Mapper SQL 不再手写 `COUNT`、`LIMIT` 和 `OFFSET`，只保留按任务查询及 `started_at DESC, id DESC` 排序，分页 SQL 由 PageHelper 拦截生成；
7. 返回 `executionId`、状态、开始时间、结束时间、耗时毫秒数和失败原因，并返回总条数与总页数；
8. `RUNNING` 记录尚无结束时间，因此 `durationMs` 返回 `null`，不在查询时计算动态运行时长；
9. 根目录执行 `mvn test` 已通过，共 13 个测试、0 个失败、0 个错误；
10. 当前只能标记为“代码与单元测试通过”，仍需重启本机服务，并通过 Apifox 与 MySQL 完成真实分页、排序和字段验收；
11. 查询真实验收通过后，再创建最小 `pulseops-demo-worker`，让示例任务自动调用 `start -> success/fail`，替代 Apifox 手工模拟上报；不提前引入 Redis、MQ 或 Agent。

## 18. 2026-08-22 demo-worker 自动上报进度

本次新增独立 Maven 模块 `pulseops-demo-worker`，用于模拟真实被监控业务项目：

1. 根聚合项目已加入 `pulseops-demo-worker` 模块，该模块不连接 PulseOps 数据库，也不提供 Controller；
2. 新增 `PulseOpsClient`，通过 `RestClient` 调用现有 `start`、`success`、`fail` 三个上报接口，并自动携带 Bearer `integrationKey`；
3. `integrationKey` 通过 `PULSEOPS_INTEGRATION_KEY` 环境变量注入，不写入仓库；
4. HTTP 客户端默认连接超时 1 秒、读取超时 2 秒；三个上报方法都采用 fail-open，上报失败只记录日志，不能阻断或覆盖原业务结果；
5. 新增 `MonitoredJobRunner`，执行顺序固定为 `tryStart -> businessTask -> trySuccess/tryFail`，失败上报后重新抛出原业务异常；
6. 失败原因为空时使用异常类名，超过服务端限制时截断为 1000 字符；
7. 新增 `success-demo-job` 和 `fail-demo-job` 两个 `@Scheduled` 示例，分别模拟正常完成和数据库连接超时；
8. 演示任务默认关闭，只有 `DEMO_JOBS_ENABLED=true` 才会执行，避免误产生执行记录；
9. 新增 Spring 上下文、业务编排和 HTTP 协议测试，覆盖三个接口的 URL、Bearer Header、JSON 请求体、executionId 解析以及 start 上报失败时业务继续执行；演示任务关闭时允许不配置 integrationKey 并正常启动；
10. 根目录执行 `mvn test` 已通过：`pulseops-server` 13 个测试、`pulseops-demo-worker` 8 个测试，共 21 个测试，0 个失败、0 个错误；
11. 当前仅能标记为“代码与自动化测试完成”，仍需先在 PulseOps 创建两个对应 jobCode 的监控任务，再启动 server 与 demo-worker，最后通过查询接口和 MySQL 检查真实 `RUNNING -> SUCCESS/FAILED`；
12. demo-worker 真实验收通过后，阶段 1 的推荐演示链路完成，下一步进入 `TIMEOUT` 超时检测；不提前加入 Starter/AOP、Redis、MQ 或 Agent。

## 19. 2026-08-23 TIMEOUT 超时检测进度

本次完成“已开始但未收到终态上报的执行记录自动超时”小闭环：

1. `pulseops-server` 启用 Spring Scheduling，新增 `ExecutionTimeoutScanner`，默认启动 5 秒后开始扫描，之后每轮结束 5 秒后再次扫描；扫描间隔可通过 `PULSEOPS_TIMEOUT_SCAN_INTERVAL_MS` 调整；
2. Scanner 只负责定时触发，具体状态流转进入 `ExecutionTimeoutService`，保持关键状态变更必须经过 Service 层的边界；
3. Mapper 使用一条 MySQL `UPDATE ... INNER JOIN`，把满足 `started_at + max_duration_seconds <= detectedAt` 的 `RUNNING` 记录更新为 `TIMEOUT`；
4. 更新 SQL 保留 `status = 'RUNNING'` 条件，因此超时扫描与 `success/fail` 并发时只有一个终态更新能够成功，不会把已经完成的记录覆盖成 `TIMEOUT`；
5. `finished_at` 和 `updated_at` 保存系统发现超时的时间，`failure_message` 保存任务配置的最大允许时长，便于执行记录查询直接展示原因；
6. `pulseops-demo-worker` 新增 `timeout-demo-job`，该任务只发送 `start`，故意不发送 `success/fail`，用于模拟进程中断或终态上报丢失；
7. 根目录执行 `mvn test` 已通过：`pulseops-server` 15 个测试、`pulseops-demo-worker` 9 个测试，共 24 个测试，0 个失败、0 个错误；
8. 当前只能标记为“代码与自动化测试完成”。仍需在 PulseOps 创建 `timeout-demo-job`，为便于测试把 `maxDurationSeconds` 设置为较小正整数，重启 server 和 demo-worker，再通过查询接口与 MySQL 确认 `RUNNING -> TIMEOUT`；
9. 本次没有自动创建事故；事故表、事故状态机与 TIMEOUT 后创建事故属于下一个独立小闭环，也没有引入 Redis、MQ 或 Agent。

## 20. 2026-08-23 TIMEOUT 自动创建事故进度

本次完成“TIMEOUT 执行记录自动生成 OPEN 事故”小闭环：

1. 新增 `po_incident` 表，保存所属应用、监控任务、触发事故的执行记录、事故类型、事故状态、标题、摘要和检测时间；
2. 当前事故类型只实际创建 `TIMEOUT`，表结构为后续 `FAILED/MISSED/ABNORMAL` 预留合法枚举；事故状态预留 `OPEN/ACKNOWLEDGED/PROCESSING/RECOVERED/CLOSED`，本次只创建 `OPEN`，尚未实现状态流转；
3. 使用 `(job_execution_id, incident_type)` 唯一约束保证同一条执行记录最多只有一条 TIMEOUT 事故；
4. 新增 `IncidentMapper` 和 `IncidentService`。Mapper 只选择还没有对应事故的 TIMEOUT 执行记录，并用 `INSERT IGNORE` 配合唯一约束抵御定时扫描重复执行或并发插入；
5. `ExecutionTimeoutService` 在同一个事务中先执行 `RUNNING -> TIMEOUT`，再调用 `IncidentService` 创建事故；事故写入失败时执行状态更新也会回滚，下一轮可以重新尝试；
6. 每轮扫描都会补查缺少事故的历史 TIMEOUT 记录，因此部署前已经产生的 TIMEOUT 也可以补建 OPEN 事故；
7. Scanner 日志会分别输出本轮更新的 TIMEOUT 数量和新建的 OPEN 事故数量；
8. 根目录执行 `mvn test` 已通过：`pulseops-server` 18 个测试、`pulseops-demo-worker` 9 个测试，共 27 个测试，0 个失败、0 个错误；
9. 当前只能标记为“代码与自动化测试完成”。必须先执行 `04_create_incident_table.sql`，再重启 server；否则定时扫描访问不存在的 `po_incident` 会失败；
10. 本次尚未增加事故查询 Controller，也未实现事故确认、处理、恢复和关闭。下一小闭环应先完成事故分页查询，再开发受 Service 校验的事故状态机。

## 21. 2026-08-23 事故分页查询进度

本次完成“按接入应用分页查询事故”后端小闭环：

1. 新增 `GET /api/v1/applications/{applicationId}/incidents`，查询参数为 `pageNum` 和 `pageSize`，默认分别为 1 和 10，`pageSize` 最大为 100；
2. 新增 `Incident` 领域对象，用于映射 `po_incident` 字段，并通过关联 `po_job_execution` 读取对外 UUID `executionId`；接口不暴露数据库内部的 `job_execution_id`；
3. 新增 `IncidentListItemResponse` 和 `IncidentPageResponse`，返回事故 ID、任务 ID、执行 ID、事故类型、事故状态、标题、摘要、检测时间和创建时间，以及总条数与总页数；
4. 新增 `IncidentQueryService`。查询前校验接入应用存在，避免查询不存在应用的数据；
5. 继续使用 PageHelper 分页，`PageHelper.startPage(pageNum, pageSize)` 后的下一条 MyBatis 查询固定为事故列表查询，Mapper SQL 不手写 `COUNT/LIMIT/OFFSET`；
6. `IncidentMapper` 新增按 `application_id` 查询，并使用 `detected_at DESC, id DESC` 保证最近检测到的事故排在前面；
7. 根目录执行 `mvn test` 已通过：`pulseops-server` 21 个测试、`pulseops-demo-worker` 9 个测试，共 30 个测试，0 个失败、0 个错误；
8. 当前只能标记为“代码与自动化测试完成”。仍需先执行 `04_create_incident_table.sql`，重启 server，产生一条 TIMEOUT 事故，再通过 Apifox 和 MySQL 验证分页、排序和字段；
9. 本次只实现查询，没有修改事故状态。下一小闭环是事故状态机，先实现 `OPEN -> ACKNOWLEDGED`，所有状态校验和原子更新继续放在 Service 与 Mapper 中。

## 22. 2026-08-23 事故确认进度

本次完成事故状态机的第一条合法流转：`OPEN -> ACKNOWLEDGED`。

> 后续产品决定已调整：独立“确认”会让使用者多点击一次，却不能证明已经开始处理，因此当前接口已由第 23 节的“接手并开始处理”取代。本节保留为设计演进记录，不再代表当前 API。

1. 新增 `POST /api/v1/applications/{applicationId}/incidents/{incidentId}/acknowledge`，当前请求无 Body；
2. 新增 `IncidentStatusService`，先校验接入应用存在，再使用 `(application_id, incident_id)` 查询事故，避免操作其他应用的事故；
3. Service 只允许 `OPEN -> ACKNOWLEDGED`，事故已确认或处于其他状态时返回 HTTP 409；
4. Mapper 新增 `acknowledgeIfOpen` 原子更新，SQL 保留 `status = 'OPEN'` 条件，重复点击或并发确认时只有一次能够成功；
5. 如果 Service 查询后、执行更新前事故状态被其他请求修改，Mapper 返回 0，Service 返回 HTTP 409，提示刷新后重试；
6. 新增 `IncidentStatusResponse`，返回事故 ID、原状态、新状态和更新时间；
7. 根目录执行 `mvn test` 已通过：`pulseops-server` 25 个测试、`pulseops-demo-worker` 9 个测试，共 34 个测试，0 个失败、0 个错误；
8. 当前没有用户登录与权限模块，因此尚未保存 `acknowledged_by` 和 `acknowledged_at`；当前以 `updated_at` 记录状态更新时间。以后接入用户与权限后再增加确认人和确认来源，不在本次提前扩表；
9. 当前只能标记为“代码与自动化测试完成”。仍需先完成事故表及 OPEN 事故前置数据，然后重启 server，通过 Apifox 验证首次确认成功、重复确认 409 和数据库状态；
10. 下一小闭环应实现 `ACKNOWLEDGED -> PROCESSING`，继续复用 Service 合法流转校验与 Mapper 原子更新方式，不一次生成后续全部状态。

## 23. 2026-08-23 事故接手并开始处理进度

用户决定当前阶段采用一个动作完成“接手并开始处理”，避免把“确认看到”和“实际开始处理”拆成两个没有必要的连续按钮。

1. 当前接口调整为 `POST /api/v1/applications/{applicationId}/incidents/{incidentId}/start-processing`，请求无 Body；
2. 新事故默认允许 `OPEN -> PROCESSING`，表示操作者点击后已经接手并着手处理；
3. 为兼容此前已经进入 `ACKNOWLEDGED` 的数据，也允许 `ACKNOWLEDGED -> PROCESSING`；独立 `/acknowledge` 接口不再作为当前 API 提供；
4. Service 继续先校验应用和事故归属，只允许原状态为 `OPEN` 或 `ACKNOWLEDGED`，其他状态返回 HTTP 409；
5. Mapper 使用一条带 `status IN ('OPEN', 'ACKNOWLEDGED')` 条件的原子更新写入 `PROCESSING`，重复点击或并发操作时只有一次能够成功；
6. 响应继续返回真实原状态、新状态和更新时间，因此兼容数据会返回 `ACKNOWLEDGED -> PROCESSING`，新数据返回 `OPEN -> PROCESSING`；
7. 当前仍未引入用户登录与指派字段，因此只能表达“该事故已被系统中的操作者接手”，暂时不能记录具体处理人；
8. 根目录执行 `mvn test` 已通过：`pulseops-server` 26 个测试、`pulseops-demo-worker` 9 个测试，共 35 个测试，0 个失败、0 个错误；
9. 当前只能标记为“代码与自动化测试完成”。仍需在本机重启 server，通过 Apifox 验证首次开始处理成功、重复请求返回 409，并用 MySQL 确认状态为 `PROCESSING`；
10. 下一小闭环不应继续机械增加状态按钮，而应先设计最小恢复动作与恢复结果验证，再决定 `PROCESSING -> RECOVERED` 的触发条件。

## 24. 2026-08-23 事故恢复验证进度

本次完成基于真实执行证据的 `PROCESSING -> RECOVERED` 小闭环，不允许操作者在没有验证证据时直接把事故标记为已恢复。

1. 新增 `POST /api/v1/applications/{applicationId}/incidents/{incidentId}/recover`；请求 Body 为 `verificationExecutionId`，表示用哪一次后续执行证明任务已经恢复；
2. 新增 `05_add_incident_recovery_evidence.sql`，为 `po_incident` 增加 `recovery_execution_id` 和 `recovered_at`；恢复证据保存为 `po_job_execution.id` 外键，不只停留在接口响应中；
3. Service 只允许 `PROCESSING -> RECOVERED`，其他事故状态返回 HTTP 409；
4. Service 使用 `(application_id, verificationExecutionId)` 查询验证执行记录，不能使用其他应用的执行记录作为证据；
5. 验证执行记录必须和事故属于同一个 `job_id`，状态必须为 `SUCCESS`，并且 `started_at` 必须晚于事故的 `detected_at`；因此其他任务、失败执行或事故发生前的历史成功记录都不能证明恢复；
6. Mapper 使用一条带 `status = 'PROCESSING'` 条件的原子更新，同时写入 `RECOVERED`、恢复执行记录主键、恢复时间和更新时间；重复请求或并发恢复时只有一次能够成功；
7. 新增 `RecoverIncidentRequest` 和 `IncidentRecoveryResponse`，响应返回事故 ID、原状态、新状态、对外验证执行 ID 和恢复时间；
8. 根目录执行 `mvn test` 已通过：`pulseops-server` 32 个测试、`pulseops-demo-worker` 9 个测试，共 41 个测试，0 个失败、0 个错误；
9. 当前只能标记为“代码与自动化测试完成”。真实联调前必须先执行 `05_add_incident_recovery_evidence.sql` 再重启 server，否则事故查询和恢复 SQL 会访问尚不存在的新字段；
10. Apifox 验收需要先为事故所属的同一个任务创建一次新的执行并上报 `SUCCESS`，再把返回的 `executionId` 放进 recover 请求；验证后检查事故状态、`recovery_execution_id` 和 `recovered_at`；
11. 本次没有实现 `RECOVERED -> CLOSED`，也没有增加事故操作日志、用户身份或 Agent 自动恢复。下一小闭环应完成事故关闭与操作审计。

## 25. 2026-08-24 事故关闭与操作审计进度

本次完成 `RECOVERED -> CLOSED` 事故关闭，并为现有的人工事故状态操作增加最小持久化审计。

1. 新增 `POST /api/v1/applications/{applicationId}/incidents/{incidentId}/close`；请求 Body 使用必填的 `closeNote`，去除首尾空格后最长 1000 个字符；
2. Service 只允许 `RECOVERED -> CLOSED`，未通过恢复验证的事故不能直接关闭，其他状态返回 HTTP 409；
3. Mapper 使用带 `status = 'RECOVERED'` 条件的原子更新，同时写入 `close_note`、`closed_at` 和 `updated_at`，重复请求或并发关闭时只有一次成功；
4. 新增 `06_add_incident_close_and_operation_log.sql`，为 `po_incident` 增加关闭说明与关闭时间，并创建 `po_incident_operation_log`；
5. 操作日志记录 `START_PROCESSING`、`RECOVER`、`CLOSE` 三类操作，以及所属应用、事故、原状态、新状态、操作详情和操作时间；
6. 状态更新和操作日志写入位于同一个 `@Transactional` Service 方法中，审计写入异常时状态更新一并回滚；
7. 当前没有登录与权限模块，因此审计尚不记录具体操作人；不能虚构 `operator_id`，以后接入用户身份或 Agent 后再增加操作者类型和身份；
8. 根目录执行 `mvn test` 已通过：`pulseops-server` 35 个测试、`pulseops-demo-worker` 9 个测试，共 44 个测试，0 个失败、0 个错误；
9. 当前只能标记为“代码与自动化测试完成”。真实联调前必须先执行 `06_add_incident_close_and_operation_log.sql` 再重启 server；
10. Apifox 应使用一个真实 `RECOVERED` 事故调用 close：首次请求预期成功并返回 `CLOSED`，重复请求预期 HTTP 409；MySQL 需检查 `po_incident.status/close_note/closed_at` 和对应的 `po_incident_operation_log`；
11. 事故主状态链现已形成 `OPEN -> PROCESSING -> RECOVERED -> CLOSED`。完成真实验收后，下一小闭环推荐实现 `MISSED` 漏跑检测及其 OPEN 事故创建，不提前引入 Agent。

## 26. 2026-08-24 MISSED 漏跑检测进度

本次完成“到达 Cron 预期时间并超过宽限期仍未收到 start 上报，则产生 MISSED 执行记录和 OPEN 事故”的自动检测小闭环。

1. 新增 `07_add_missed_detection.sql`：为 `po_monitored_job` 增加 `next_expected_at`，为 `po_job_execution` 增加 `scheduled_at`，并允许 MISSED 记录的 `started_at` 为空；
2. 新建监控任务时，`MonitoredJobService` 使用 Spring `CronExpression` 计算并保存下一次预期执行时间；迁移前已经存在且 `next_expected_at` 为空的任务，由首次扫描初始化为扫描时刻之后的下一次 Cron，不追溯制造历史漏跑事故；
3. 新增 `ExecutionMissedScanner`，默认每 5 秒调用 `ExecutionMissedService`；扫描周期可通过 `PULSEOPS_MISSED_SCAN_INTERVAL_MS` 和 `PULSEOPS_MISSED_INITIAL_DELAY_MS` 调整；
4. 当 `next_expected_at + grace_seconds <= detectedAt` 时，Mapper 检查本次预期窗口内是否已有实际 start；没有则创建状态为 `MISSED` 的执行记录，`scheduled_at` 保存预期时间、`started_at` 保持空、`finished_at` 保存判定时间；
5. start 匹配窗口还受下一次 Cron 时间限制，避免宽限时间大于 Cron 间隔时，同一次 start 被多个预期执行重复使用；
6. `po_job_execution(job_id, scheduled_at)` 唯一约束防止同一任务同一预期时间重复创建 MISSED 记录；推进 `next_expected_at` 时使用旧预期时间作为更新条件，降低并发扫描重复处理风险；
7. MISSED 执行记录创建后，通过 `IncidentService -> IncidentMapper` 自动创建 `incident_type = 'MISSED'`、`status = 'OPEN'` 的事故，事故仍关联真实的 `job_execution_id`；
8. 执行记录分页响应新增 `scheduledAt`；MISSED 没有实际开始时间，因此 `startedAt` 和 `durationMs` 返回 null；排序改为按 `COALESCE(started_at, scheduled_at)` 倒序；
9. 单次扫描每个任务最多处理 100 个积压预期时间，防止高频 Cron 在服务长时间停机后一次事务无限处理；后续扫描会继续推进；
10. 根目录执行 `mvn test` 已通过：`pulseops-server` 41 个测试、`pulseops-demo-worker` 9 个测试，共 50 个测试，0 个失败、0 个错误；
11. 当前只能标记为“代码与自动化测试完成”。真实验收前必须先执行 `07_add_missed_detection.sql`，然后重新启动 `pulseops-server`；
12. 真实验收建议新建 Cron 为 `0 * * * * ?`、`graceSeconds = 10` 的测试任务，不启动对应 worker，也不调用 start；等待下一分钟加 10 秒和扫描间隔后，确认执行列表出现 `MISSED`，并检查 `po_job_execution`、`po_incident` 和任务推进后的 `next_expected_at`；
13. 重复等待多轮扫描不应为同一个 `(job_id, scheduled_at)` 创建重复 MISSED；如果预期窗口内调用了 start，则该轮不应创建 MISSED；
14. 当前尚未替用户执行真实 MySQL 迁移和定时扫描验收；这些边界不能通过单元测试推断为完成。FAILED 自动创建事故见第 27 节，ABNORMAL 最低处理数量断言见第 28 节。

## 27. 2026-08-24 FAILED 自动创建事故进度

本次完成“外部业务明确上报 fail 后，FAILED 执行记录自动生成 OPEN 事故”的小闭环。

1. 继续复用 `POST /api/v1/ingest/executions/{executionId}/fail`，没有新增 Controller 或新的失败上报接口；
2. `ExecutionReportService` 原子完成 `RUNNING -> FAILED` 后，立即通过 `IncidentService` 创建 `incident_type = 'FAILED'`、`status = 'OPEN'` 的事故；
3. FAILED 状态更新与事故创建位于同一个事务中；事故 SQL 抛出异常时，执行记录的 FAILED 更新也会回滚，避免只记录失败却没有事故；
4. `IncidentMapper` 根据内部 `job_execution_id` 定位刚结束的执行记录，只为 `status = 'FAILED'` 的记录创建事故；标题包含任务名称，摘要包含对外 `executionId` 和上报的 `failureMessage`；
5. 继续使用现有 `(job_execution_id, incident_type)` 唯一约束、`LEFT JOIN` 判重和 `INSERT IGNORE`，防止同一条 FAILED 执行记录重复创建同类型事故；
6. SUCCESS 上报不会创建事故；重复 fail 仍由现有 `status = 'RUNNING'` 原子更新条件拦截并返回 HTTP 409；
7. 现有 `po_incident` 建表约束已经允许 `FAILED` 类型，因此本次不需要新增数据库迁移脚本；真实联调前仍必须确认此前的事故表及后续字段迁移均已执行；
8. 根目录执行 `mvn test` 已通过：`pulseops-server` 42 个测试、`pulseops-demo-worker` 9 个测试，共 51 个测试，0 个失败、0 个错误；
9. 当前只能标记为“代码与自动化测试完成”。仍需重启本机 `pulseops-server`，使用一条新的 RUNNING 执行记录调用 fail，并通过事故查询接口和 MySQL 确认对应 FAILED/OPEN 事故；
10. FAILED 真实验收完成后进入第 28 节的 ABNORMAL 最低处理数量断言；当前不生成复杂规则引擎。

## 28. 2026-08-24 ABNORMAL 最低处理数量断言进度

本次把 ABNORMAL 收窄为第一个可运行、可解释的业务结果断言：任务技术执行成功，但实际处理数量低于任务配置的最低期望数量。

1. 新增 `08_add_abnormal_count_assertion.sql`：`po_monitored_job.min_expected_count` 保存可选的最低期望处理数量，`po_job_execution.actual_count` 保存本次实际上报的处理数量；
2. 创建监控任务请求新增可选 `minExpectedCount`，为空表示保持原行为、不启用数量断言；该值必须大于等于 0；
3. `POST /api/v1/ingest/executions/{executionId}/success` 新增可选 Body `actualCount`；未配置数量断言的旧任务仍可无 Body 上报 success，保持兼容；
4. 已配置 `minExpectedCount` 的任务必须在 success 上报中提供 `actualCount`，缺失时返回 HTTP 400，执行记录保持 RUNNING，允许调用方补齐参数后重试；
5. 当 `actualCount >= minExpectedCount` 时，执行记录正常进入 SUCCESS；当 `actualCount < minExpectedCount` 时，技术成功被业务断言判定为 ABNORMAL，并保存实际数量与具体异常原因；
6. ABNORMAL 状态写入后，通过 `IncidentService -> IncidentMapper` 自动创建 `incident_type = 'ABNORMAL'`、`status = 'OPEN'` 的事故；状态更新与事故创建在同一事务内；
7. ABNORMAL 事故继续复用现有 `OPEN -> PROCESSING -> RECOVERED -> CLOSED` 状态链。恢复证据必须是同一个任务在事故发生后新产生且满足数量断言的 SUCCESS 执行记录；
8. 执行记录分页响应新增 `actualCount`，用于同时展示业务上报值、最终状态和异常原因；
9. 当前只实现最低处理数量这一种规则，没有提前实现动态表达式、金额差异、成功率、历史基线或通用规则引擎；这些应在真实需求出现后逐步增加；
10. 根目录执行 `mvn test` 已通过：`pulseops-server` 46 个测试、`pulseops-demo-worker` 9 个测试，共 55 个测试，0 个失败、0 个错误；三个 Mapper XML 也已完成 XML 解析校验；
11. 当前只能标记为“代码与自动化测试完成”。真实验收前必须先执行 `08_add_abnormal_count_assertion.sql`，再重启 `pulseops-server`；否则 Mapper 查询新增字段时会报数据库列不存在；
12. 真实验收应同时覆盖：低于阈值产生 ABNORMAL/OPEN、高于或等于阈值产生 SUCCESS 且不创建事故、配置阈值但不传 actualCount 返回 400，以及使用后续 SUCCESS 执行完成恢复验证。

## 29. 2026-08-24 Spring Boot Starter 注解与 AOP 自动上报进度

本次进入阶段 3 的第一个最小闭环：业务项目在方法上增加 `@PulseMonitoredJob(code = "...")` 后，由 Starter 的 Spring AOP 自动执行 `start -> success/fail` 上报。

1. 根 Maven 聚合新增独立模块 `pulseops-spring-boot-starter`，Starter 不连接 PulseOps 数据库，只通过已有 HTTP ingest API 上报；
2. 新增运行时方法注解 `@PulseMonitoredJob`，当前只包含稳定的 `code`，必须与 PulseOps 中已存在任务的 `jobCode` 一致；
3. 新增 `PulseMonitoredJobAspect`：目标方法执行前调用 start，正常返回后调用 success，抛出异常时调用 fail，并继续抛出同一个原始异常；
4. start 上报失败时仍然执行业务方法；success/fail 上报失败只记录日志，不改变业务返回值或原业务异常，保持 fail-open；
5. 失败原因为空时使用异常类名，超过服务端限制时截断到 1000 个字符；
6. 新增 `PulseOpsReporterClient`，固定调用现有 start/success/fail 接口并携带 `Authorization: Bearer <integrationKey>`；默认连接超时 1 秒、读取超时 2 秒；
7. 新增 `PulseOpsAutoConfiguration` 和 Boot 4 自动配置导入文件；Starter 默认启用，也可通过 `pulseops.enabled=false` 关闭；配置包括 `base-url`、`integration-key` 和两个超时时间；
8. 自动配置显式启用 AspectJ 自动代理，并通过真实 Spring `ApplicationContextRunner` 验证业务 Bean 被代理、注解方法实际触发 start 和 success，而不只验证 Bean 存在；
9. 根目录执行 `mvn test` 已通过：`pulseops-server` 46 个、`pulseops-spring-boot-starter` 10 个、`pulseops-demo-worker` 9 个，共 65 个测试，0 个失败、0 个错误；
10. 当前 Starter 只负责执行状态自动上报，尚未实现应用启动时扫描注解并自动注册/更新任务；因此使用注解前仍需在 PulseOps 手动创建相同 jobCode 的任务；
11. 当前 AOP success 不自动提取 ABNORMAL 的 `actualCount`，启用 `minExpectedCount` 的任务暂不应使用本版无 Body 的 Starter success 上报；结果数量提取属于后续独立小闭环；
12. 当前没有把 demo-worker 现有手写 `MonitoredJobRunner` 迁移到 Starter，以便先独立验证 Starter 边界。下一步应让 demo-worker 引入 Starter，选一个已手动创建的任务完成真实注解/AOP/HTTP/MySQL 验收，再决定自动注册功能。
