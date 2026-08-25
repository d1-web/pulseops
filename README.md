# PulseOps

PulseOps 是一个面向后台定时任务的可观测、业务结果验证与事故恢复平台。

Spring `@Scheduled` 等调度框架负责“何时执行任务”；PulseOps 关注任务是否按时开始、是否正常结束、业务结果是否符合预期，以及故障发生后如何基于执行证据完成恢复与审计。

> 当前仓库已完成主要后端闭环与 Spring Boot Starter 的第一版，仍处于持续开发阶段。Redis、MQ、Agent 和跨调度框架接入属于后续路线，不作为当前已实现能力。

## 核心能力

- 应用与监控任务管理：使用 `integrationKey + jobCode` 识别接入应用和任务，密钥仅以 SHA-256 哈希保存。
- 执行事件上报：提供 `start / success / fail` HTTP 接口，以 `executionId` 标识一次执行。
- 异常自动识别：支持 `FAILED`、`TIMEOUT`、`MISSED`，以及基于最低处理数量断言的 `ABNORMAL`。
- 事故恢复闭环：实现 `OPEN -> PROCESSING -> RECOVERED -> CLOSED` 状态流转。
- 恢复证据校验：恢复操作必须绑定同一任务在事故发生后产生的 `SUCCESS` 执行记录。
- 操作审计：事故状态更新与操作日志写入处于同一事务，审计失败时整体回滚。
- Starter 自动接入：通过 `@PulseMonitoredJob` 与 Spring AOP 自动完成 `start -> success/fail` 上报。
- Fail-open：监控平台不可用时记录错误，但不改变原业务方法的返回值或异常。

## 模块结构

```text
pulseops
├─ pulseops-server               # 平台服务端、状态判断与事故闭环
├─ pulseops-spring-boot-starter  # 注解、AOP、自动配置与 HTTP 上报客户端
└─ pulseops-demo-worker          # 正常、失败、超时等演示任务
```

## 技术栈

- Java 21
- Spring Boot 4.1
- Spring MVC、Validation、Spring AOP、声明式事务
- MyBatis、MySQL、PageHelper
- Maven 多模块、JUnit 5、Mockito

## 关键设计

### 1. 应用与任务归属

服务端先根据 Bearer `integrationKey` 识别应用，再使用 `(application_id, job_code)` 或 `(application_id, execution_id)` 定位数据，避免应用之间越权操作同名任务或执行记录。

### 2. 原子状态流转

状态变更由 Service 层校验业务规则，Mapper 更新同时携带原状态条件。例如事故恢复只允许 `PROCESSING -> RECOVERED`，重复请求或并发更新只能有一次成功。

### 3. 异常与事故

- `FAILED`：业务系统明确上报执行失败。
- `TIMEOUT`：任务已上报开始，但超过最大执行时长仍未收到终态。
- `MISSED`：超过 Cron 预期时间和宽限期仍未收到开始上报。
- `ABNORMAL`：技术执行成功，但实际上报的处理数量低于最低期望数量。

异常执行会自动关联一条 `OPEN` 事故，后续复用统一的处理、恢复、关闭和审计链路。

### 4. Starter Fail-open

业务方法增加 `@PulseMonitoredJob(code = "daily-report")` 后，Starter 通过 AOP 自动上报执行状态。连接与读取均设置短超时；上报失败只记录日志，业务方法继续执行。

```java
@PulseMonitoredJob(code = "daily-report")
@Scheduled(cron = "0 0 2 * * ?")
public void generateDailyReport() {
    // 原业务逻辑
}
```

## 主要接口

```http
POST /api/v1/applications
POST /api/v1/applications/{applicationId}/jobs

POST /api/v1/ingest/executions/start
POST /api/v1/ingest/executions/{executionId}/success
POST /api/v1/ingest/executions/{executionId}/fail

GET  /api/v1/applications/{applicationId}/jobs/{jobId}/executions
GET  /api/v1/applications/{applicationId}/incidents

POST /api/v1/applications/{applicationId}/incidents/{incidentId}/start-processing
POST /api/v1/applications/{applicationId}/incidents/{incidentId}/recover
POST /api/v1/applications/{applicationId}/incidents/{incidentId}/close
```

## 本地运行

### 1. 创建数据库并执行迁移

按顺序执行：

```text
pulseops-server/src/main/resources/sql/01_create_application_table.sql
...
pulseops-server/src/main/resources/sql/08_add_abnormal_count_assertion.sql
```

### 2. 配置环境变量

```text
DB_USERNAME=<your-username>
DB_PASSWORD=<your-password>
DB_URL=jdbc:mysql://localhost:3306/pulseops?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
```

### 3. 运行测试

```bash
mvn test
```

当前 Maven 聚合测试共 65 个：`pulseops-server` 46 个、`pulseops-spring-boot-starter` 10 个、`pulseops-demo-worker` 9 个。

### 4. 启动服务端

```bash
mvn -pl pulseops-server spring-boot:run
```

demo-worker 默认关闭任务调度，完成应用、任务和密钥配置后再显式启用，避免启动即产生演示数据。

## 当前边界

- 已完成：执行上报、分页查询、超时/漏跑检测、失败/业务异常事故、事故恢复与关闭、操作审计、Starter AOP 自动上报。
- 已通过：65 个自动化测试。
- 待继续验收：部分最新数据库迁移对应的真实 HTTP/MySQL 联调，以及 Starter 接入 demo-worker 的完整运行验证。
- 尚未实现：Web 控制台、自动注册、Redis/MQ 可靠事件链路、XXL-JOB/PowerJob 接入、Agent 诊断与受控恢复。

## 后续路线

1. 完成 Starter 自动注册与 demo-worker 真实接入验收。
2. 补充 Docker Compose、接口示例和架构图。
3. 在真实可靠性问题出现后引入幂等、重试、Outbox 与消息队列。
4. 在事故数据闭环稳定后接入只读诊断 Agent，再逐步增加审批、执行、验证和审计。

