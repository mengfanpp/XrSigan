# XrSigan Server

XrSigan 后端：`/api/v1/**` REST API，以及可选的 Thymeleaf 官网门户。

管理端请使用同仓的 `XrSigan-console`。

## 构建

先安装 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core)：

```bash
cd ../../XrSigan-core && mvn -DskipTests install
cd ../XrSigan/XrSigan-server && mvn -DskipTests package
```

默认端口 `8088`。数据库脚本见 `docs/db/`。

## 许可证

Apache License 2.0
