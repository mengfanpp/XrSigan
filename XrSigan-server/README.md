# XrSigan Server

XrSigan 后端：`/api/v1/**` REST API，以及可选的 Thymeleaf 官网门户。

管理端请使用同仓的 `XrSigan-console`。

## 构建

`com.appsbj:sigan-* :2.0.0` 已在 Maven Central。直接打包即可：

```bash
mvn -DskipTests package
```

改核心库时，先在 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 执行 `mvn test install`。

默认端口 `8088`。数据库脚本见 `docs/db/`。

## 许可证

Apache License 2.0
