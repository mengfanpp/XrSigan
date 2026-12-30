#!/usr/bin/env bash
# 把仓库里的 docker-compose.yml 转成直接拉镜像的版本。
# 用法: render-release-compose.sh <镜像前缀> <版本> > docker-compose.yml
# 例:   render-release-compose.sh ghcr.io/mengfanpp/xrsigan 2.2.0
set -euo pipefail

prefix="${1:?缺少镜像前缀}"
version="${2:?缺少版本号}"
source_file="$(dirname "$0")/../../docker-compose.yml"

cat <<HEADER
# XrSigan ${version}
# 启动: docker compose up -d
# 访问: http://localhost:8080/console/  初始账号 admin / aaaaaa，登录后请立即修改密码。
# 下面 \${...} 中的变量可写在同目录的 .env 文件里。
name: xrsigan

HEADER

awk -v prefix="$prefix" -v version="$version" '
  !started && /^services:/ { started = 1 }
  !started { next }
  /^  [a-z0-9_-]+:/ { service = $1; sub(":", "", service) }
  /^    build:/ {
    print "    image: " prefix "-" service ":" version
    skipping = 1
    replaced++
    next
  }
  skipping && /^      / { next }
  { skipping = 0; print }
  END { if (replaced != 2) { print "未找到预期的 build 段" > "/dev/stderr"; exit 1 } }
' "$source_file"
