#!/usr/bin/env bash
# Compose 冒烟测试：首页跳转、管理端页面、版本号、登录、重建容器后上传文件仍在。
# 会重建容器，请只对测试环境执行。通过 COMPOSE_FILE / COMPOSE_PROJECT_NAME / XRSIGAN_PORT 指定环境。
# 用法: smoke-test.sh [期望版本号]
set -euo pipefail

base="http://127.0.0.1:${XRSIGAN_PORT:-8080}"
expected_version="${1:-}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

fail() { echo "FAIL: $*" >&2; exit 1; }
ok() { echo "OK: $*"; }

wait_ready() {
  for _ in $(seq 1 90); do
    if curl -fsS -o /dev/null "$base/api/v1/public/branding" 2>/dev/null; then return 0; fi
    sleep 2
  done
  fail "服务在 180 秒内没有就绪"
}

redis_cli() {
  docker compose exec -T redis redis-cli -a "${REDIS_PASSWORD:-xrsigan}" --no-auth-warning "$@"
}

wait_ready

headers="$(curl -sS -o /dev/null -D - "$base/")"
echo "$headers" | grep -Eq '^HTTP/[0-9.]+ 30[12]' || fail "首页没有跳转: $headers"
echo "$headers" | grep -Eiq '^location: .*/console/' || fail "首页跳转地址不对: $headers"
ok "首页跳转到 /console/"

curl -fsS "$base/console/login" | grep -q 'id="app"' || fail "管理端页面不可用"
ok "管理端页面可访问"

branding="$(curl -fsS "$base/api/v1/public/branding")"
version="$(echo "$branding" | jq -r '.data.systemVersion')"
[ -n "$version" ] && [ "$version" != "null" ] && [ "$version" != "dev" ] || fail "版本号异常: $version"
if [ -n "$expected_version" ] && [ "$version" != "$expected_version" ]; then
  fail "版本号为 $version，期望 $expected_version"
fi
ok "版本号 $version"

captcha_id=""
captcha=""
if [ "$(echo "$branding" | jq -r '.data.captchaEnabled')" = "true" ]; then
  captcha_id="$(curl -fsS "$base/api/v1/auth/captcha" | jq -r '.data.captchaId // empty')"
  [ -n "$captcha_id" ] || fail "获取验证码失败"
  key="$(redis_cli --scan --pattern "*api_captcha:$captcha_id" | tr -d '\r')"
  [ -n "$key" ] || fail "Redis 中没有验证码"
  captcha="$(redis_cli get "$key" | tr -d '\r"')"
fi

body="$(jq -nc --arg c "$captcha" --arg i "$captcha_id" \
  '{username:"admin",password:"aaaaaa",captcha:$c,captchaId:$i}')"
login="$(curl -fsS -H 'Content-Type: application/json' -d "$body" "$base/api/v1/auth/login")"
token="$(echo "$login" | jq -r '.data.token // empty')"
[ -n "$token" ] || fail "登录失败: $login"
curl -fsS -o /dev/null -H "Authorization: Bearer $token" "$base/api/v1/admin/bootstrap" || fail "登录后无法读取后台信息"
changed="$(curl -fsS -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
  -d '{"currentPassword":"aaaaaa","newPassword":"Aaaaaa1!","confirmPassword":"Aaaaaa1!"}' \
  "$base/api/v1/admin/profile/change-password")"
echo "$changed" | jq -e '.success == true' >/dev/null || fail "修改默认密码失败: $changed"
ok "登录成功"

# 2MB，超过 nginx 默认的 1MB 上限
head -c 2097152 /dev/urandom > "$work/smoke.bin"
upload="$(curl -fsS -H "Authorization: Bearer $token" -F "file=@$work/smoke.bin" "$base/api/v1/admin/uploads")"
url="$(echo "$upload" | jq -r '.data.publicUrl // empty')"
[ -n "$url" ] || fail "上传失败: $upload"
ok "上传文件 $url"

docker compose up -d --force-recreate --no-build --wait --wait-timeout 240
wait_ready
curl -fsS -H "Authorization: Bearer $token" -o "$work/downloaded" "$base$url" || fail "重建容器后无法下载文件"
cmp -s "$work/smoke.bin" "$work/downloaded" || fail "重建容器后文件内容不一致"
ok "重建容器后文件仍在"
