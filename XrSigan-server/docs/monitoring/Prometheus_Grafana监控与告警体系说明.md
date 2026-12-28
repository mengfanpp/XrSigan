# Prometheus + Grafana 监控与告警体系说明

> 本文档描述如何在 `XrSigan` 项目中集成 Prometheus + Grafana，实现系统级、应用级与业务级的实时监控与告警。

---

## 📋 概述

**Prometheus + Grafana** 是一个强大的监控和可视化解决方案，用于监控 Spring Boot 应用的性能、健康状态和业务指标。

### 什么是 Prometheus（普罗米修斯）？

**Prometheus** 是一个开源的监控和告警系统，具有以下特点：

- ✅ **时间序列数据库**：专门用于存储时间序列数据（指标随时间变化）
- ✅ **拉取模式**：主动从应用拉取指标数据（Pull Model）
- ✅ **多维数据模型**：支持标签（Labels）进行多维度查询
- ✅ **强大的查询语言**：PromQL 用于数据查询和分析
- ✅ **告警规则**：支持配置告警规则，当指标异常时自动告警

### 什么是 Grafana（格拉法纳）？

**Grafana** 是一个开源的数据可视化和监控平台：

- ✅ **丰富的图表**：支持折线图、柱状图、饼图、热力图等多种图表类型
- ✅ **仪表盘**：可以创建自定义监控仪表盘
- ✅ **数据源集成**：支持 Prometheus、InfluxDB、MySQL、PostgreSQL 等多种数据源
- ✅ **告警通知**：支持邮件、钉钉、企业微信、Slack 等多种通知方式
- ✅ **用户友好**：直观的界面，易于配置和使用

---

## 1. 方案概览

| 组件 | 角色 | 说明 |
| --- | --- | --- |
| Spring Boot Actuator | 指标暴露端 | 提供 `/actuator/**` 指标端点 |
| Micrometer | 指标采集适配层 | 采集 JVM / Spring / 自定义指标，格式化为 Prometheus 格式 |
| Prometheus | 监控与存储 | 定时从应用拉取指标，存储时序数据，执行 PromQL 查询与告警评估 |
| Grafana | 可视化与告警 | 读取 Prometheus 数据，展示仪表盘并配置告警（可联动 Alertmanager） |

### 数据流

```
┌─────────────┐         ┌──────────────┐         ┌─────────────┐
│             │         │              │         │             │
│ Spring Boot │ ──────> │ Prometheus   │ <────── │  Grafana    │
│  Application│         │  (采集存储)  │         │  (可视化)    │
│             │         │              │         │             │
└─────────────┘         └──────────────┘         └─────────────┘
      │                        │                        │
      │                        │                        │
      │ 暴露指标端点            │ 拉取指标                │ 查询展示
      │ /actuator/prometheus    │ 存储时间序列            │ 告警通知
```

### 工作流程

1. **Spring Boot 应用**：通过 Spring Boot Actuator 暴露指标端点（`/actuator/prometheus`）
2. **Prometheus**：定期（如每15秒）从应用拉取指标数据，存储到时间序列数据库
3. **Grafana**：从 Prometheus 查询数据，通过图表和仪表盘可视化展示
4. **告警**：当指标超过阈值时，Prometheus 或 Grafana 触发告警通知

---

## 2. 监控指标类型

### 2.1 JVM 指标

监控 Java 虚拟机的运行状态：

- **内存使用**：堆内存、非堆内存、元空间使用情况
- **GC 信息**：垃圾回收次数、耗时
- **线程信息**：线程数量、线程状态
- **类加载**：类加载数量

**示例指标**：
```
jvm_memory_used_bytes{area="heap"}  # 堆内存使用量
jvm_gc_pause_seconds_count          # GC 次数
jvm_threads_live_threads            # 活跃线程数
```

### 2.2 HTTP 指标

监控 HTTP 请求的性能：

- **请求数量**：总请求数、按状态码分类的请求数
- **响应时间**：平均响应时间、P95/P99 响应时间
- **错误率**：4xx、5xx 错误比例

**示例指标**：
```
http_server_requests_seconds_count{method="GET",uri="/api/users"}  # 请求总数
http_server_requests_seconds_sum{method="GET",uri="/api/users"}    # 总响应时间
http_server_requests_seconds_max{method="GET",uri="/api/users"}    # 最大响应时间
```

### 2.3 数据库指标

监控数据库连接和查询性能：

- **连接池**：活跃连接数、空闲连接数、等待连接数
- **查询性能**：查询次数、查询耗时
- **事务信息**：事务提交/回滚次数

**示例指标**：
```
hikaricp_connections_active{pool="HikariPool-1"}  # 活跃连接数
hikaricp_connections_idle{pool="HikariPool-1"}    # 空闲连接数
```

### 2.4 业务指标

监控业务相关的自定义指标：

- **用户登录次数**：每日/每小时登录用户数
- **审批流程数量**：待审批、已审批、已拒绝数量
- **API 调用量**：各接口的调用次数和成功率
- **错误统计**：按错误类型统计的错误数量

**示例指标**：
```
business_user_login_total{status="success"}  # 登录成功次数
business_approval_pending_count               # 待审批数量
business_api_calls_total{endpoint="/api/users"}  # API 调用次数
```

### 2.5 系统指标

监控服务器资源使用情况：

- **CPU 使用率**：CPU 使用百分比
- **内存使用率**：系统内存使用情况
- **磁盘 I/O**：磁盘读写速度
- **网络流量**：网络接收/发送流量

> **注意**：系统指标需要通过 node_exporter 采集，不在本文档范围内。

---

## 3. 项目端改造

### 3.1 引入依赖

在 `pom.xml` 中新增：

```xml
<!-- Actuator：暴露健康检查与指标端点 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- Micrometer Prometheus Registry：把指标输出为 Prometheus 可读格式 -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

### 3.2 配置 Actuator 端点

在 `application.yml` 增加：

```yaml
management:
  endpoints:
    web:
      base-path: /actuator
      exposure:
        include: health,info,prometheus,metrics
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: ${spring.application.name:web-starter}
      environment: ${spring.profiles.active:dev}
```

> **安全建议**：生产环境可通过 IP 白名单 / Basic Auth / API Gateway 控制 `/actuator/prometheus` 访问。

### 3.3 配置安全（可选）

如果需要保护监控端点，在 `SecurityConfig` 中配置：

```java
@Configuration
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // 允许访问 Prometheus 端点（或需要认证）
                .requestMatchers("/actuator/prometheus").permitAll()
                // 其他监控端点需要认证
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            );
        return http.build();
    }
}
```

### 3.4 验证指标端点

启动应用后，访问指标端点：

```bash
# 访问 Prometheus 格式的指标
curl http://localhost:8086/actuator/prometheus

# 访问健康检查
curl http://localhost:8086/actuator/health

# 访问所有指标（JSON 格式）
curl http://localhost:8086/actuator/metrics
```

**示例输出**（`/actuator/prometheus`）：
```
# HELP jvm_memory_used_bytes The amount of used memory
# TYPE jvm_memory_used_bytes gauge
jvm_memory_used_bytes{area="heap",id="PS Survivor Space"} 1.048576E7
jvm_memory_used_bytes{area="heap",id="PS Old Gen"} 2.097152E8

# HELP http_server_requests_seconds_count The total number of HTTP requests
# TYPE http_server_requests_seconds_count counter
http_server_requests_seconds_count{method="GET",uri="/api/users",status="200"} 150.0
```

### 3.5 自定义业务指标（可选）

```java
@Service
public class MetricsService {

    private final Counter loginCounter;
    private final Timer approvalTimer;
    private final Gauge activeUsersGauge;

    public MetricsService(MeterRegistry registry) {
        // 计数器：登录次数
        this.loginCounter = Counter.builder("user_login_total")
            .description("用户登录总次数")
            .tag("type", "login")
            .register(registry);

        // 计时器：审批耗时
        this.approvalTimer = Timer.builder("approval_duration_seconds")
            .description("审批流程耗时")
            .publishPercentileHistogram()
            .register(registry);

        // 仪表盘：活跃用户数
        this.activeUsersGauge = Gauge.builder("user_active_count", 
            () -> getActiveUserCount())
            .description("当前活跃用户数")
            .register(registry);
    }

    public void recordLogin() {
        loginCounter.increment();
    }

    public <T> T recordApproval(Supplier<T> action) {
        return approvalTimer.record(action);
    }
    
    private double getActiveUserCount() {
        // 实现获取活跃用户数的逻辑
        return userService.countActiveUsers();
    }
}
```

在业务代码中使用：

```java
@Autowired
private MetricsService metricsService;

public void login(String username) {
    // 业务逻辑
    userService.login(username);
    // 记录指标
    metricsService.recordLogin();
}
```

---

## 4. Prometheus 部署与配置

### 4.1 安装

```bash
# 下载 Prometheus（以 Linux 为例）
wget https://github.com/prometheus/prometheus/releases/download/v2.50.0/prometheus-2.50.0.linux-amd64.tar.gz
tar -xzf prometheus-2.50.0.linux-amd64.tar.gz
cd prometheus-2.50.0.linux-amd64
```

### 4.2 配置 `prometheus.yml`

```yaml
global:
  scrape_interval: 15s      # 每15秒采集一次
  evaluation_interval: 15s  # 每15秒评估一次告警规则

scrape_configs:
  # 监控 XrSigan 应用
  - job_name: 'web-starter'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8086']  # 替换为实际应用地址
        labels:
          app: 'web-starter'
          env: 'prod'
```

> **注意**：可将 `localhost:8086` 替换为实际域名或 IP，若部署多实例，直接追加 `targets`。

### 4.3 启动

```bash
./prometheus --config.file=prometheus.yml
# 默认访问 http://localhost:9090
```

### 4.4 验证

访问 Prometheus Web UI：`http://localhost:9090`

- **Status → Targets**：查看采集目标状态（应该显示 `UP`）
- **Graph**：输入 PromQL 查询，例如 `jvm_memory_used_bytes{area="heap"}`

---

## 5. Grafana 部署与配置

### 5.1 安装（以 Debian 为例）

```bash
sudo apt-get install -y software-properties-common
sudo add-apt-repository "deb https://packages.grafana.com/oss/deb stable main"
sudo apt-get update
sudo apt-get install grafana
sudo systemctl enable --now grafana-server
# 访问 http://localhost:3000  默认账号/密码：admin / admin
```

### 5.2 添加数据源

1. 登录 Grafana → `Connections` → `Data sources`
2. 选择 **Prometheus**
3. `URL` 填写 `http://localhost:9090`（Prometheus 地址）
4. 保存并测试

### 5.3 创建仪表盘

可以创建以下监控面板：

#### JVM Heap 使用率

```promql
sum(jvm_memory_used_bytes{area="heap"}) / sum(jvm_memory_max_bytes{area="heap"}) * 100
```

#### HTTP QPS（每秒请求数）

```promql
sum(rate(http_server_requests_seconds_count[1m]))
```

#### 95% 响应时间

```promql
histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket[5m])) by (le))
```

#### 数据库连接池使用率

```promql
hikaricp_connections_active{application="web-starter"} / 
hikaricp_connections_max{application="web-starter"} * 100
```

#### 错误率

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / 
sum(rate(http_server_requests_seconds_count[5m])) * 100
```

### 5.4 导入社区仪表盘

Grafana 提供了丰富的社区仪表盘模板，可以直接导入：

- **Spring Boot 2.1 Statistics**：Dashboard ID `4701`
- **JVM Micrometer**：Dashboard ID `11378`

**导入步骤**：
1. Grafana → `Dashboards` → `Import`
2. 输入 Dashboard ID（如 `4701`）
3. 选择 Prometheus 数据源
4. 点击 `Import`

---

## 6. 告警配置

### 6.1 Prometheus 告警规则

创建 `alerts.yml`：

```yaml
groups:
  - name: web-starter-alerts
    rules:
      # 内存使用率告警
      - alert: HighMemoryUsage
        expr: (sum(jvm_memory_used_bytes{area="heap"}) / sum(jvm_memory_max_bytes{area="heap"})) > 0.8
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "内存使用率超过 80%"
          description: "应用 {{ $labels.app }} 当前内存使用率：{{ $value | printf \"%.2f\" }}%"

      # HTTP 错误率告警
      - alert: HighHttpErrorRate
        expr: sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) > 0.1
        for: 5m
        labels:
          severity: critical
        annotations:
          summary: "HTTP 5xx 错误率过高"
          description: "5xx QPS 超过 0.1，当前值：{{ $value }}"

      # 响应时间告警
      - alert: HighResponseTime
        expr: histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket[5m])) by (le)) > 2
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "响应时间过长"
          description: "应用 {{ $labels.app }} 95% 响应时间超过 2 秒，当前值：{{ $value }} 秒"
```

在 `prometheus.yml` 中引用该文件：

```yaml
rule_files:
  - "alerts.yml"
```

重启 Prometheus 后，可以在 `http://localhost:9090/alerts` 查看告警规则状态。

### 6.2 Alertmanager（可选）

Alertmanager 用于处理告警通知（邮件、钉钉、企业微信等）。

#### 安装 Alertmanager

```bash
wget https://github.com/prometheus/alertmanager/releases/download/v0.27.0/alertmanager-0.27.0.linux-amd64.tar.gz
tar -xzf alertmanager-0.27.0.linux-amd64.tar.gz
cd alertmanager-0.27.0.linux-amd64
```

#### 配置告警通知

编辑 `alertmanager.yml`：

```yaml
route:
  group_by: ['alertname']
  group_wait: 10s
  group_interval: 10s
  repeat_interval: 1h
  receiver: 'web.hook'

receivers:
  # 邮件通知
  - name: 'email'
    email_configs:
      - to: 'admin@example.com'
        from: 'alert@example.com'
        smarthost: 'smtp.example.com:587'
        auth_username: 'alert@example.com'
        auth_password: 'password'
  
  # 钉钉通知
  - name: 'dingding'
    webhook_configs:
      - url: 'https://oapi.dingtalk.com/robot/send?access_token=xxx'
        send_resolved: true
  
  # 企业微信通知
  - name: 'wechat'
    webhook_configs:
      - url: 'https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=xxx'
```

#### 启动 Alertmanager

```bash
./alertmanager --config.file=alertmanager.yml
```

#### 在 Prometheus 中配置 Alertmanager

在 `prometheus.yml` 中添加：

```yaml
alerting:
  alertmanagers:
    - static_configs:
        - targets: ['localhost:9093']  # Alertmanager 地址
```

---

## 7. 监控维度建议

| 类别 | 指标 | 说明 |
| --- | --- | --- |
| **系统级** | CPU、内存、磁盘 | 可通过节点导出器（node_exporter）采集 |
| **JVM 级** | Heap/Non-Heap、GC 次数、线程数 | Actuator 默认提供 |
| **Spring 级** | HTTP 请求、DataSource、Cache、定时任务 | 需开启相关指标 |
| **业务级** | 登录次数、审批耗时、待办数量 | 需 Micrometer 自定义指标 |
| **安全级** | 登录失败次数、验证码触发数量 | 结合业务逻辑记录 |

---

## 8. 常见问题

| 问题 | 原因与解决方案 |
| --- | --- |
| `/actuator/prometheus` 无数据 | 检查 `micrometer-registry-prometheus` 是否加入依赖、Actuator 是否暴露该端点 |
| Prometheus 报 `context deadline exceeded` | 拉取超时，检查网络、防火墙、TLS 或 Basic Auth 配置 |
| 图表无数据 | Grafana 查询时间跨度过小/过大；PromQL 语法错误 |
| 告警太频繁 | `for` 时间太短；指标本身波动大，可使用 `increase`、`irate` 平滑 |
| 指标过多导致性能下降 | 调整 `scrape_interval`；关闭不必要指标；分组部署多个 Prometheus |

---

## 9. 落地步骤速览

1. **代码层**：引入 Actuator + Micrometer，暴露 `/actuator/prometheus`
2. **基础设施**：部署 Prometheus，配置 `scrape_configs`
3. **可视化**：部署 Grafana，配置 Prometheus 数据源，导入仪表盘
4. **告警**：在 Prometheus 或 Grafana 中配置告警规则，联动 Alertmanager/通知渠道
5. **持续优化**：按照业务场景逐步补充自定义指标和仪表盘

---

## 10. 实际应用场景

### 场景 1：性能监控
- 监控 API 响应时间，识别慢接口
- 优化数据库查询性能
- 分析系统瓶颈

### 场景 2：资源监控
- 监控 JVM 内存使用，防止内存泄漏
- 监控数据库连接池，防止连接耗尽
- 监控 Redis 连接状态

### 场景 3：业务监控
- 用户登录趋势分析
- 审批流程统计
- 系统使用率分析

### 场景 4：故障预警
- 内存泄漏预警
- 数据库连接耗尽预警
- 异常请求量预警

---

## 11. 总结

通过集成 Prometheus + Grafana 监控体系，可以为 `XrSigan` 提供：

- ✅ **实时可观测性**：实时监控应用性能、系统资源、业务指标
- ✅ **主动告警**：异常情况及时通知，快速响应
- ✅ **可视化展示**：直观的图表和仪表盘，便于分析
- ✅ **历史分析**：长期趋势分析，支持容量规划

这对于生产环境至关重要，能够帮助团队：
- 🔍 **快速定位问题**：通过监控数据快速定位性能瓶颈
- 📈 **优化性能**：基于监控数据优化系统性能
- 🛡️ **保障稳定**：提前发现问题，保障系统稳定运行

---

## 12. 相关文档

- [部署文档](launch/DEPLOYMENT.md)：应用部署和运维指南
- [API 文档](../README.md#api-文档)：API 接口文档
- [Spring Boot Actuator 官方文档](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)
- [Prometheus 官方文档](https://prometheus.io/docs/)
- [Grafana 官方文档](https://grafana.com/docs/)

---

通过以上方案，可以为 `XrSigan` 提供**实时可观测性**与**主动告警**能力，帮助团队在生产环境中快速定位问题、评估容量并持续优化系统性能。
