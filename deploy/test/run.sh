#!/bin/bash
# Dựng thử cả hệ thống production trên máy này rồi kiểm tra, xong thì xoá. Cần Docker và jar của backend:
#   (cd backend && ./gradlew bootJar) && deploy/test/run.sh
# Dùng project Docker riêng (finora-deploytest) nên không đụng dữ liệu local. KEEP=1 thì giữ lại để xem.
set -euo pipefail
cd "$(dirname "$0")/.."
# Git Bash trên Windows: đừng đổi /etc/... thành đường dẫn Windows
export MSYS_NO_PATHCONV=1
export COMPOSE_PROJECT_NAME=finora-deploytest COMPOSE_PATH_SEPARATOR=: COMPOSE_FILE=compose.yml:test/compose.yml
export FINORA_ENV_FILE=test/.env BACKEND_IMAGE=finora-backend-test
work=test/.work
api=https://api.localhost:18443/api/v1

# Chỉ xoá những gì chính lần chạy này tạo ra: đã có sẵn dữ liệu cùng tên thì dừng, không đụng vào
if [ -n "$(docker ps -aq --filter "label=com.docker.compose.project=$COMPOSE_PROJECT_NAME")" ] ||
    [ -n "$(docker volume ls -q --filter "label=com.docker.compose.project=$COMPOSE_PROJECT_NAME")" ]; then
    echo "Còn container hoặc dữ liệu của lần chạy trước. Xem rồi tự xoá: docker compose -p $COMPOSE_PROJECT_NAME down --volumes" >&2
    exit 1
fi

compose() { docker compose --env-file "$FINORA_ENV_FILE" "$@"; }
cleanup() {
    status=$?
    [ $status = 0 ] || { echo "--- LỖI, log gần nhất:"; compose logs --tail 25 2>&1 | cut -c1-300; }
    [ -n "${KEEP:-}" ] || { compose down --volumes --timeout 5 > /dev/null 2>&1; rm -rf "$work" "$FINORA_ENV_FILE"; }
    exit $status
}
trap cleanup EXIT
ok() { echo "  ĐẠT  $1"; }
fail() { echo "  HỎNG $1"; exit 1; }
# check <mô tả> <kết quả mong đợi> <kết quả thật>
check() { if [ "$2" = "$3" ]; then ok "$1"; else fail "$1: mong đợi '$2', nhận '$3'"; fi; }
has() { if grep -qi -- "$2" <<< "$3"; then ok "$1"; else fail "$1: không thấy '$2' trong: ${3:0:400}"; fi; }

secret() { od -An -N32 -tx1 /dev/urandom | tr -d ' \n'; }
mkdir -p "$work"
proxy_secret=$(secret)
sed -e "s/^API_DOMAIN=.*/API_DOMAIN=api.localhost/" -e "s|^APP_BASE_URL=.*|APP_BASE_URL=https://finora.test|" \
    -e "s/^POSTGRES_ADMIN_PASSWORD=.*/&$(secret)/" -e "s/^DB_PASSWORD=.*/&$(secret)/" \
    -e "s/^PROXY_SHARED_SECRET=.*/&$proxy_secret/" -e "s/^SMTP_HOST=.*/&mailpit/" -e "s/^SMTP_PORT=.*/SMTP_PORT=1025/" \
    -e "s/^SMTP_USERNAME=.*/&test/" -e "s/^SMTP_PASSWORD=.*/&test/" \
    -e "s|^BACKUP_S3_ENDPOINT=.*|BACKUP_S3_ENDPOINT=http://storage:9000|" \
    -e "s/^BACKUP_S3_ACCESS_KEY_ID=.*/&test-key/" -e "s/^BACKUP_S3_SECRET_ACCESS_KEY=.*/&test-secret/" \
    -e "\$aBACKUP_S3_PROVIDER=Rclone" .env.example > "$FINORA_ENV_FILE"

# Gọi API như trình duyệt đi qua Vercel: web METHOD ĐƯỜNG_DẪN [JSON]. In thân response, mã HTTP nằm ở $work/status
web() {
    local token
    token=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$work/cookies" 2> /dev/null || true)
    curl -sk --resolve api.localhost:18443:127.0.0.1 -b "$work/cookies" -c "$work/cookies" -D "$work/headers" -o "$work/body" \
        -w '%{http_code}' -X "$1" "$api$2" -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $token" \
        -H "X-Finora-Proxy-Secret: $proxy_secret" -H "X-Finora-Client-IP: 203.0.113.7" ${3:+--data "$3"} > "$work/status"
    cat "$work/body"
}
expect() { check "$1" "$2" "$(cat "$work/status")"; }
running_tag() { sed -n 's/^IMAGE_TAG=//p' "$FINORA_ENV_FILE"; }
admin_sql() { compose exec -T postgres psql -U postgres -qAtc "$1"; }

echo "1. Đóng gói và khởi động"
docker build --quiet --tag "$BACKEND_IMAGE:v1" ../backend > /dev/null
docker tag "$BACKEND_IMAGE:v1" "$BACKEND_IMAGE:v2"
./release.sh v1
check "Đang chạy v1" v1 "$(running_tag)"

echo "2. HTTPS và những gì mở ra Internet"
web GET /auth/csrf > /dev/null
expect "Gọi API qua HTTPS" 204
has "Có HSTS" "strict-transport-security: max-age=31536000" "$(cat "$work/headers")"
has "Cookie có Secure" "xsrf-token=.*secure" "$(cat "$work/headers")"
check "HTTP bị chuyển sang HTTPS" 308 "$(curl -s -o /dev/null -w '%{http_code}' -H 'Host: api.localhost' http://127.0.0.1:18080/)"
check "Ngoài /api trả 404" 404 \
    "$(curl -sk --resolve api.localhost:18443:127.0.0.1 -o /dev/null -w '%{http_code}' https://api.localhost:18443/)"
web GET /docs > /dev/null
if [ "$(cat "$work/status")" = 200 ]; then fail "Tài liệu API bị lộ"; else ok "Tài liệu API đã tắt"; fi
check "Chỉ Caddy mở cổng" caddy \
    "$(compose ps --format '{{.Service}} {{.Ports}}' | grep -- '->' | grep -v mailpit | cut -d' ' -f1)"
check "Backend không chạy bằng root" 10001 "$(compose exec -T backend id -u)"
check "Tài khoản database không phải quản trị" f "$(admin_sql "SELECT rolsuper FROM pg_roles WHERE rolname = 'finora'")"

echo "3. Dùng thử"
web POST /auth/register '{"fullName":"Thu Deploy","email":"deploy@example.com","password":"matkhau-thu-123","confirmPassword":"matkhau-thu-123"}' > /dev/null
expect "Đăng ký" 201
has "Cookie phiên có Secure và HttpOnly" "finora_session=.*secure.*httponly" "$(cat "$work/headers")"
web GET /auth/csrf > /dev/null
web POST /wallets '{"name":"Tien mat","type":"CASH","initialBalance":"1500000"}' > /dev/null
expect "Tạo ví" 201
for format in XLSX PDF; do
    web GET "/reports/export?format=$format&report=TRANSACTIONS" > /dev/null
    expect "Xuất $format" 200
done
check "PDF đúng định dạng" "%PDF" "$(head -c4 "$work/body")"
web POST /auth/forgot-password '{"email":"deploy@example.com"}' > /dev/null
expect "Quên mật khẩu" 202
for _ in $(seq 20); do
    id=$(curl -s http://127.0.0.1:18025/api/v1/messages | grep -o '"ID":"[^"]*"' | head -1 | cut -d'"' -f4 || true)
    [ -z "$id" ] || break
    sleep 0.5
done
has "Email gửi qua kết nối mã hoá, liên kết đúng địa chỉ web" "https://finora.test/reset-password" \
    "$(curl -s "http://127.0.0.1:18025/api/v1/message/${id:-none}")"

echo "4. Giả IP khi gọi thẳng vào API"
# Mỗi IP được đăng ký 5 lần mỗi giờ. Không có khoá của Vercel mà tự khai IP khác nhau thì vẫn phải bị tính là một
token=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$work/cookies")
for i in 1 2 3 4 5 6; do
    code=$(curl -sk --resolve api.localhost:18443:127.0.0.1 -o /dev/null -w '%{http_code}' -b "$work/cookies" \
        -X POST "$api/auth/register" -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $token" \
        -H "X-Forwarded-For: 198.51.100.$i" -H "X-Real-IP: 198.51.100.$i" -H "Forwarded: for=198.51.100.$i" \
        -H "X-Finora-Client-IP: 198.51.100.$i" -H "X-Finora-Proxy-Secret: khoa-sai" \
        --data "{\"fullName\":\"Gia IP\",\"email\":\"deploy@example.com\",\"password\":\"matkhau-thu-123\",\"confirmPassword\":\"matkhau-thu-123\"}")
    [ "$code" != 403 ] || fail "Kiểm tra giả IP không chạy được vì CSRF"
done
check "Đổi IP giả vẫn bị giới hạn" 429 "$code"

echo "5. Sao lưu và khôi phục"
backup=daily/$(compose exec -T backup backup)
has "Bản sao lưu đã lên kho" "$backup" "$(./restore.sh list)"
has "Diễn tập khôi phục" "1 tài khoản, 1 ví, 1 giao dịch; số dư khớp sổ cái" "$(./restore.sh drill)"
check "Diễn tập xong không để lại database" 0 "$(admin_sql "SELECT count(*) FROM pg_database WHERE datname LIKE 'finora_%'")"
web POST /wallets '{"name":"Tao sau khi sao luu","type":"CASH","initialBalance":"9"}' > /dev/null
expect "Tạo ví thứ hai" 201
FINORA_CONFIRM=yes ./restore.sh replace "$backup" > "$work/restore.log" 2>&1 || { cat "$work/restore.log"; fail "Khôi phục"; }
web GET /wallets > /dev/null
expect "Phiên đăng nhập cũ hết hiệu lực" 401
rm "$work/cookies"
web GET /auth/csrf > /dev/null
web POST /auth/login '{"email":"deploy@example.com","password":"matkhau-thu-123"}' > /dev/null
expect "Đăng nhập lại" 200
body=$(web GET /wallets)
has "Ví cũ còn, số dư đúng" '"currentBalance":"1500000.00"' "$body"
if grep -q "Tao sau khi" <<< "$body"; then fail "Dữ liệu chưa quay về bản sao lưu"; else ok "Dữ liệu quay về đúng bản sao lưu"; fi

echo "6. Đổi phiên bản"
before=$(./restore.sh list | wc -l)
./release.sh v2 > "$work/release.log" 2>&1 || { cat "$work/release.log"; fail "Lên v2"; }
check "Lên v2" v2 "$(running_tag)"
check "Có sao lưu trước khi đổi" $((before + 1)) "$(./restore.sh list | wc -l)"
printf 'FROM %s\nENTRYPOINT ["sh", "-c", "echo hong; exit 1"]\n' "$BACKEND_IMAGE:v1" |
    docker build --quiet --tag "$BACKEND_IMAGE:broken" - > /dev/null
if ./release.sh broken > "$work/release.log" 2>&1; then fail "Bản hỏng mà vẫn báo thành công"; fi
check "Bản hỏng thì tự quay về v2" v2 "$(running_tag)"
web GET /wallets > /dev/null
expect "App vẫn chạy, vẫn đăng nhập" 200

echo "7. Log không lộ khoá"
compose stop backend > /dev/null 2>&1
# Caddy giữ request 45 giây (Caddyfile) rồi mới ghi lỗi kèm header của request
curl -sk --max-time 60 --resolve api.localhost:18443:127.0.0.1 -o /dev/null -H "X-Finora-Proxy-Secret: $proxy_secret" "$api/auth/csrf" || true
sleep 1
compose logs > "$work/all.log" 2>&1
has "Caddy có ghi lỗi khi backend tắt" '"X-Finora-Client-Ip"\|"logger":"http.log.error"' "$(cat "$work/all.log")"
if grep -q "$proxy_secret" "$work/all.log"; then fail "Khoá của Vercel nằm trong log"; else ok "Không có khoá của Vercel trong log"; fi

echo "TẤT CẢ ĐỀU ĐẠT"
