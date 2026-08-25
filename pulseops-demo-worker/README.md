# pulseops-demo-worker

这是 PulseOps 阶段 1 的被监控示例项目。它不提供 Controller，也不连接 PulseOps 数据库，而是在定时任务执行前后主动调用 PulseOps HTTP 上报接口。

## 前置数据

先在同一个 PulseOps 接入应用下创建两个监控任务：

| jobCode | Cron | 用途 |
| --- | --- | --- |
| `success-demo-job` | `0 * * * * ?` | 每分钟执行一次并上报成功 |
| `fail-demo-job` | `30 * * * * ?` | 每分钟第 30 秒执行并上报失败 |

## 启动配置

在 PowerShell 中配置环境变量：

```powershell
$env:PULSEOPS_BASE_URL="http://localhost:8080"
$env:PULSEOPS_INTEGRATION_KEY="创建应用时得到的明文 integrationKey"
$env:DEMO_JOBS_ENABLED="true"
```

先启动 `pulseops-server`，再运行 `DemoWorkerApplication`。

也可以在项目根目录执行：

```powershell
mvn -pl pulseops-demo-worker spring-boot:run
```

任务默认关闭；只有 `DEMO_JOBS_ENABLED=true` 时才会执行，避免误产生演示记录。

## 验收结果

正常任务应形成：

```text
RUNNING -> SUCCESS
```

失败任务应形成：

```text
RUNNING -> FAILED
failure_message = 模拟数据库连接超时
```

最后调用执行记录分页查询接口，确认两种记录都能查到。
