# PulseOps Server

当前已实现三个后端小闭环的代码：创建接入应用、在指定应用下创建监控任务，以及任务 `start` 上报。`start` 上报仍需执行建表脚本并完成真实 HTTP/MySQL 验收。

项目根目录已经提供 Maven 聚合 `pom.xml`。使用 IntelliJ 时请直接打开外层 `pulseops` 目录，然后加载根目录的 `pom.xml`；`pulseops-server` 会作为 Maven 子模块自动导入。

## 1. 初始化数据库

在 DataGrip 中执行：

`src/main/resources/sql/01_create_application_table.sql`

然后执行：

`src/main/resources/sql/02_create_monitored_job_table.sql`

最后执行：

`src/main/resources/sql/03_create_job_execution_table.sql`

## 2. 配置当前 PowerShell

```powershell
$env:DB_USERNAME = "你的MySQL用户名"
$env:DB_PASSWORD = "你的MySQL密码"
```

凭据只保存在当前终端环境变量中，不要提交到 Git。

## 3. 编译和测试

在外层 `pulseops` 根目录执行：

```powershell
mvn test
```

## 4. 启动服务

```powershell
mvn spring-boot:run
```

## 5. 调用接口

```powershell
$body = @{
    name = "pulseops-demo-worker"
    description = "PulseOps 演示任务应用"
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/api/v1/applications" `
    -ContentType "application/json" `
    -Body $body
```

成功时 HTTP 状态码为 `201`。响应中的 `integrationKey` 只展示这一次，数据库只保存它的 SHA-256 哈希。

## 6. 创建监控任务

把 URL 中的 `1` 替换成真实的接入应用 ID：

```powershell
$jobBody = @{
    jobCode = "daily-report"
    name = "每日统计报告"
    cronExpression = "0 0 2 * * ?"
    maxDurationSeconds = 600
    graceSeconds = 300
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/api/v1/applications/1/jobs" `
    -ContentType "application/json" `
    -Body $jobBody
```

成功时 HTTP 状态码为 `201`。`cronExpression` 使用 Spring 六段 Cron；它只记录任务预期执行时间，当前不会由 PulseOps 代替业务系统执行任务。

## 7. 上报任务开始

把创建应用时只展示一次的 `integrationKey` 填入请求头，并确保 `jobCode` 已在该应用下创建：

```powershell
$integrationKey = "创建应用时返回的完整 integrationKey"
$startBody = @{
    jobCode = "daily-report"
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/api/v1/ingest/executions/start" `
    -Headers @{ Authorization = "Bearer $integrationKey" } `
    -ContentType "application/json" `
    -Body $startBody
```

成功时 HTTP 状态码为 `201`，响应包含 `executionId`、`jobCode`、`RUNNING` 状态和 `startedAt`。这个 `executionId` 会在后续 `success/fail` 上报中使用。

## 运行时调用链

```text
PowerShell/Postman
  -> ApplicationController
  -> ApplicationService
  -> ApplicationMapper
  -> ApplicationMapper.xml
  -> MySQL po_application
```

创建监控任务的调用链：

```text
PowerShell/Apifox
  -> MonitoredJobController
  -> MonitoredJobService
  -> ApplicationMapper（确认应用存在）
  -> MonitoredJobMapper
  -> MonitoredJobMapper.xml
  -> MySQL po_monitored_job
```

任务 `start` 上报的调用链：

```text
demo-worker/Apifox
  -> ExecutionReportController
  -> ExecutionReportService
  -> ApplicationMapper（校验 integrationKey 与应用状态）
  -> MonitoredJobMapper（按应用和 jobCode 定位启用任务）
  -> JobExecutionMapper
  -> JobExecutionMapper.xml
  -> MySQL po_job_execution（写入 RUNNING）
```
