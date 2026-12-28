# MySQL 和 PostgreSQL 双数据库支持规划

## 📋 概述

本文档规划如何让项目同时支持 MySQL 和 PostgreSQL 两种数据库，实现数据库无关性，提高项目的灵活性和可移植性。

---

## 🎯 目标

1. **零代码修改切换数据库**：通过配置文件切换数据库类型
2. **保持功能一致性**：两种数据库下功能完全一致
3. **最小化维护成本**：通过抽象层减少重复代码
4. **向后兼容**：现有 PostgreSQL 代码不受影响

---

## 🔍 数据库差异分析

### 1. UUID 类型和生成

| 特性 | PostgreSQL | MySQL |
|------|-----------|-------|
| UUID 类型 | 原生支持 `UUID` | 使用 `CHAR(36)` 或 `BINARY(16)` |
| UUID 生成函数 | `uuid_generate_v4()` | `UUID()` |
| UUID 扩展 | 需要 `CREATE EXTENSION "uuid-ossp"` | 不需要 |

**影响范围**：
- 所有实体类的 `@Id` 字段（UUID类型）
- SQL 脚本中的默认值
- 数据初始化脚本

### 2. 数据类型差异

| 类型 | PostgreSQL | MySQL |
|------|-----------|-------|
| 时间戳 | `TIMESTAMP` | `DATETIME` 或 `TIMESTAMP` |
| 文本类型 | `TEXT` | `TEXT` 或 `LONGTEXT` |
| 布尔类型 | `BOOLEAN` | `TINYINT(1)` 或 `BOOLEAN` |
| JSON 类型 | `JSONB` | `JSON` |

**影响范围**：
- SQL 脚本中的表结构定义
- 实体类的字段映射

### 3. SQL 语法差异

| 特性 | PostgreSQL | MySQL |
|------|-----------|-------|
| 字符串连接 | `\|\|` 或 `CONCAT()` | `CONCAT()` |
| 条件判断 | `DO $$ ... END $$` | 存储过程或函数 |
| 扩展创建 | `CREATE EXTENSION` | 不支持 |
| 信息模式查询 | `information_schema` | `information_schema` |
| 索引创建 | `CREATE INDEX IF NOT EXISTS` | `CREATE INDEX IF NOT EXISTS`（MySQL 8.0+） |

**影响范围**：
- SQL 初始化脚本
- 索引优化脚本
- 数据迁移脚本

### 4. Hibernate/JPA 配置差异

| 配置项 | PostgreSQL | MySQL |
|--------|-----------|-------|
| 驱动类 | `org.postgresql.Driver` | `com.mysql.cj.jdbc.Driver` |
| 方言 | `PostgreSQLDialect` | `MySQLDialect` |
| URL 格式 | `jdbc:postgresql://host:port/db` | `jdbc:mysql://host:port/db` |

**影响范围**：
- `application.yml` 配置
- 连接池配置

---

## 📁 文件结构规划

### 1. 配置文件结构

```
src/main/resources/
├── application.yml                    # 主配置文件（通用配置）
├── application-dev.yml               # 开发环境配置
├── application-prod.yml              # 生产环境配置
└── db/
    ├── postgresql/
    │   └── application-postgresql.yml # PostgreSQL 特定配置
    └── mysql/
        └── application-mysql.yml      # MySQL 特定配置
```

### 2. SQL 脚本结构

```
docs/db/
├── postgresql/
│   ├── init_starter.sql              # PostgreSQL 初始化脚本
│   ├── init_starter_roles_data.sql   # PostgreSQL 角色数据
│   ├── indexes_optimization.sql      # PostgreSQL 索引优化
│   └── migration_unify_status.sql   # PostgreSQL 迁移脚本
├── mysql/
│   ├── init_starter.sql              # MySQL 初始化脚本
│   ├── init_starter_roles_data.sql   # MySQL 角色数据
│   ├── indexes_optimization.sql      # MySQL 索引优化
│   └── migration_unify_status.sql    # MySQL 迁移脚本
└── common/
    └── README.md                     # 数据库切换说明文档
```

---

## 🛠️ 实施方案

### 阶段一：配置层抽象（优先级：高）

#### 1.1 创建数据库配置抽象

**文件**: `src/main/resources/application.yml`

```yaml
spring:
  profiles:
    active: dev,postgresql  # 默认使用 PostgreSQL
  
  # 数据库类型配置（通过 profile 切换）
  # postgresql 或 mysql
```

**文件**: `src/main/resources/db/postgresql/application-postgresql.yml`

```yaml
spring:
  datasource:
    driver-class-name: org.postgresql.Driver
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:xrsigan}
    username: ${DB_USERNAME:xrsigan}
    password: ${DB_PASSWORD:starter_password}
  
  jpa:
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
    database-platform: org.hibernate.dialect.PostgreSQLDialect
```

**文件**: `src/main/resources/db/mysql/application-mysql.yml`

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:xrsigan}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: ${DB_USERNAME:xrsigan}
    password: ${DB_PASSWORD:starter_password}
  
  jpa:
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQLDialect
    database-platform: org.hibernate.dialect.MySQLDialect
```

#### 1.2 依赖管理

**文件**: `pom.xml`

```xml
<properties>
    <mysql.version>8.0.33</mysql.version>
    <postgresql.version>42.7.1</postgresql.version>
</properties>

<dependencies>
    <!-- PostgreSQL Driver -->
    <dependency>
        <groupId>org.postgresql</groupId>
        <artifactId>postgresql</artifactId>
        <version>${postgresql.version}</version>
    </dependency>
    
    <!-- MySQL Driver -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <version>${mysql.version}</version>
    </dependency>
</dependencies>
```

---

### 阶段二：SQL 脚本分离（优先级：高）

#### 2.1 PostgreSQL 脚本（保持现有）

**文件**: `docs/db/postgresql/init_starter.sql`

```sql
-- PostgreSQL 特定语法
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ...
);
```

#### 2.2 MySQL 脚本（新建）

**文件**: `docs/db/mysql/init_starter.sql`

```sql
-- MySQL 特定语法
CREATE TABLE IF NOT EXISTS users (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    ...
);
```

**关键差异处理**：

1. **UUID 类型**：
   - PostgreSQL: `UUID PRIMARY KEY DEFAULT uuid_generate_v4()`
   - MySQL: `CHAR(36) PRIMARY KEY DEFAULT (UUID())`

2. **扩展创建**：
   - PostgreSQL: `CREATE EXTENSION IF NOT EXISTS "uuid-ossp";`
   - MySQL: 不需要

3. **条件判断**：
   - PostgreSQL: `DO $$ ... END $$`
   - MySQL: 使用存储过程或函数，或简化逻辑

4. **索引创建**：
   - PostgreSQL: `CREATE INDEX IF NOT EXISTS idx_name ON table(column);`
   - MySQL 8.0+: `CREATE INDEX IF NOT EXISTS idx_name ON table(column);`
   - MySQL 5.7: 需要先检查索引是否存在

---

### 阶段三：代码层抽象（优先级：中）

#### 3.1 实体类保持兼容

**策略**：使用 JPA 注解，让 Hibernate 自动处理差异

```java
@Entity
@Table(name = "users")
public class User extends BaseObj {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(columnDefinition = "uuid")  // PostgreSQL
    // MySQL 会自动映射为 CHAR(36)
    private UUID id;
    
    // 其他字段保持不变
}
```

**注意**：
- `@Column(columnDefinition = "uuid")` 在 MySQL 中会被忽略
- Hibernate 会根据方言自动处理类型映射

#### 3.2 Repository 查询保持兼容

**策略**：使用 JPQL（Java Persistence Query Language），避免原生 SQL

**当前状态**：✅ 已使用 JPQL，无需修改

```java
@Query("SELECT u FROM User u WHERE u.email = :email AND u.status != -1")
Optional<User> findByEmail(@Param("email") String email);
```

**需要检查**：
- 字符串函数：`CONCAT()` 在两种数据库中都支持
- `LOWER()` 函数：两种数据库都支持
- `LIKE` 操作：两种数据库都支持

#### 3.3 创建数据库工具类（可选）

**文件**: `src/main/java/com/appsbj/starter/util/DatabaseUtil.java`

```java
package com.appsbj.starter.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 数据库工具类
 * 用于获取当前数据库类型
 *
 * @author XrSigan
 */
@Component
public class DatabaseUtil {
    
    @Autowired
    private Environment environment;
    
    /**
     * 获取当前数据库类型
     * @return "postgresql" 或 "mysql"
     */
    public String getDatabaseType() {
        String[] activeProfiles = environment.getActiveProfiles();
        for (String profile : activeProfiles) {
            if ("postgresql".equals(profile) || "mysql".equals(profile)) {
                return profile;
            }
        }
        // 默认从数据源 URL 判断
        String url = environment.getProperty("spring.datasource.url", "");
        if (url.contains("postgresql")) {
            return "postgresql";
        } else if (url.contains("mysql")) {
            return "mysql";
        }
        return "postgresql"; // 默认
    }
    
    /**
     * 判断是否为 PostgreSQL
     */
    public boolean isPostgreSQL() {
        return "postgresql".equals(getDatabaseType());
    }
    
    /**
     * 判断是否为 MySQL
     */
    public boolean isMySQL() {
        return "mysql".equals(getDatabaseType());
    }
}
```

---

### 阶段四：测试策略（优先级：中）

#### 4.1 单元测试

**策略**：使用 H2 内存数据库进行单元测试

```yaml
# src/test/resources/application-test.yml
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: create-drop
```

#### 4.2 集成测试

**策略**：使用 Testcontainers 同时测试 PostgreSQL 和 MySQL

```java
@Testcontainers
class UserRepositoryTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:13");
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
    
    // 测试两种数据库
}
```

---

## 📝 实施步骤

### 步骤 1：准备阶段（1-2天）

1. ✅ 分析现有代码，识别数据库特定语法
2. ✅ 创建规划文档（本文档）
3. ⬜ 创建 MySQL 配置文件模板
4. ⬜ 更新 `pom.xml` 添加 MySQL 依赖

### 步骤 2：SQL 脚本迁移（2-3天）

1. ⬜ 创建 `docs/db/mysql/` 目录
2. ⬜ 转换 `init_starter.sql` 为 MySQL 版本
3. ⬜ 转换 `init_starter_roles_data.sql` 为 MySQL 版本
4. ⬜ 转换 `indexes_optimization.sql` 为 MySQL 版本
5. ⬜ 转换 `migration_unify_status.sql` 为 MySQL 版本
6. ⬜ 测试 MySQL 脚本执行

### 步骤 3：配置层实现（1天）

1. ⬜ 创建 `application-postgresql.yml`
2. ⬜ 创建 `application-mysql.yml`
3. ⬜ 更新主配置文件，支持 profile 切换
4. ⬜ 测试配置切换

### 步骤 4：代码验证（2-3天）

1. ⬜ 使用 MySQL 数据库运行完整测试
2. ⬜ 验证所有功能在 MySQL 下正常工作
3. ⬜ 修复发现的兼容性问题
4. ⬜ 更新文档

### 步骤 5：文档更新（1天）

1. ⬜ 更新 `README.md`，说明数据库切换方法
2. ⬜ 更新 `DEPLOYMENT.md`，添加 MySQL 部署说明
3. ⬜ 创建 `docs/db/common/README.md`，说明数据库差异

---

## ⚠️ 注意事项

### 1. UUID 处理

**问题**：MySQL 的 `UUID()` 函数返回的是带连字符的字符串（36字符），而 PostgreSQL 的 `uuid_generate_v4()` 返回的是二进制格式。

**解决方案**：
- 实体类统一使用 `UUID` 类型（Java）
- Hibernate 会自动处理类型转换
- MySQL 使用 `CHAR(36)` 存储，PostgreSQL 使用 `UUID` 类型存储

### 2. 索引语法

**问题**：MySQL 5.7 不支持 `CREATE INDEX IF NOT EXISTS`。

**解决方案**：
- MySQL 8.0+ 支持 `IF NOT EXISTS`
- MySQL 5.7 需要先检查索引是否存在，或使用存储过程

### 3. 字符串函数

**问题**：PostgreSQL 支持 `||` 和 `CONCAT()`，MySQL 只支持 `CONCAT()`。

**解决方案**：
- 代码中统一使用 `CONCAT()`（JPQL 支持）
- 避免在原生 SQL 中使用 `||`

### 4. 时间戳处理

**问题**：PostgreSQL 的 `TIMESTAMP` 和 MySQL 的 `DATETIME` 行为略有不同。

**解决方案**：
- 使用 JPA 的 `@Temporal` 注解
- 或统一使用 `LocalDateTime`（Java 8+）

### 5. Flowable 工作流引擎

**问题**：Flowable 需要针对不同数据库进行配置。

**解决方案**：
- Flowable 支持多数据库，会自动检测数据库类型
- 确保 Flowable 配置使用 Spring Boot 的自动配置

---

## 🔄 切换数据库的方法

### 方法一：通过 Profile 切换（推荐）

```bash
# 使用 PostgreSQL
java -jar app.jar --spring.profiles.active=dev,postgresql

# 使用 MySQL
java -jar app.jar --spring.profiles.active=dev,mysql
```

### 方法二：通过环境变量

```bash
# PostgreSQL
export SPRING_PROFILES_ACTIVE=dev,postgresql

# MySQL
export SPRING_PROFILES_ACTIVE=dev,mysql
```

### 方法三：修改 application.yml

```yaml
spring:
  profiles:
    active: dev,mysql  # 改为 mysql
```

---

## 📊 兼容性矩阵

| 功能 | PostgreSQL | MySQL 8.0+ | MySQL 5.7 |
|------|-----------|------------|-----------|
| UUID 类型 | ✅ 原生支持 | ✅ CHAR(36) | ✅ CHAR(36) |
| UUID 生成 | ✅ uuid_generate_v4() | ✅ UUID() | ✅ UUID() |
| 索引 IF NOT EXISTS | ✅ | ✅ | ❌ |
| JSON 类型 | ✅ JSONB | ✅ JSON | ✅ JSON |
| 字符串连接 | ✅ \|\| 或 CONCAT | ✅ CONCAT | ✅ CONCAT |
| 时间戳 | ✅ TIMESTAMP | ✅ DATETIME/TIMESTAMP | ✅ DATETIME/TIMESTAMP |
| Hibernate 支持 | ✅ | ✅ | ✅ |
| Flowable 支持 | ✅ | ✅ | ✅ |

---

## 🎯 总结

### 优势

1. **灵活性**：用户可以根据环境选择数据库
2. **可移植性**：项目可以在不同数据库环境中部署
3. **向后兼容**：现有 PostgreSQL 代码不受影响
4. **最小改动**：主要通过配置和 SQL 脚本分离实现

### 挑战

1. **SQL 脚本维护**：需要维护两套 SQL 脚本
2. **测试复杂度**：需要测试两种数据库
3. **文档维护**：需要更新相关文档

### 建议

1. **优先支持 MySQL 8.0+**：减少兼容性问题
2. **使用 Profile 切换**：最简单的方式
3. **保持代码使用 JPQL**：避免原生 SQL
4. **定期同步 SQL 脚本**：确保两套脚本一致

---

## 📚 参考资源

- [PostgreSQL 官方文档](https://www.postgresql.org/docs/)
- [MySQL 官方文档](https://dev.mysql.com/doc/)
- [Hibernate 方言文档](https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html#portability)
- [Spring Boot 多数据源配置](https://spring.io/guides/gs/accessing-data-multi-datasource/)

---

**文档版本**: 1.0.0  
**创建日期**: 2024  
**最后更新**: 2024  
**维护者**: XrSigan Team

