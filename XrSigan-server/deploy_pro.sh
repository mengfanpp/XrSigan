#!/usr/bin/env bash
# 将生产配置覆盖到 classpath 后打包
set -euo pipefail
cp -R config_resources/pro/* src/main/resources/
mvn clean package -DskipTests
