#!/usr/bin/env bash
# 生产配置在 application-prod.yml。启动时激活 prod 与数据库 profile。
set -euo pipefail
mvn clean package -DskipTests
echo "启动示例: java -jar target/web-sigan-2.0.0.jar --spring.profiles.active=prod,mysql"
