#!/bin/sh
set -eu

data_dir="${XRSIGAN_DATA_DIR:-/data}"
mkdir -p "$data_dir"

# 未指定 JWT_SECRET 时生成随机密钥并保存在数据卷里，重建容器后保持不变。
if [ -z "${JWT_SECRET:-}" ]; then
  secret_file="$data_dir/.jwt-secret"
  if [ ! -s "$secret_file" ]; then
    (umask 077 && head -c 48 /dev/urandom | base64 | tr -d '\n' > "$secret_file")
  fi
  JWT_SECRET="$(cat "$secret_file")"
  export JWT_SECRET
fi

# shellcheck disable=SC2086
exec java ${JAVA_OPTS:-} -jar /app/app.jar "$@"
