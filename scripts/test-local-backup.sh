#!/bin/bash
# Thử sao lưu và khôi phục dữ liệu local. Chỉ chạy trên máy ảo của GitHub (workflow Deploy check), vì có bước thay dữ liệu.
set -euo pipefail
cd "$(dirname "$0")/.."
[ "${GITHUB_ACTIONS:-}" = true ] || { echo "Chỉ chạy trên GitHub Actions" >&2; exit 1; }

sed "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$(openssl rand -hex 16)/" .env.example > .env
printf 'COMPOSE_PROFILES=backup\nBACKUP_DIR=%s\n' "$RUNNER_TEMP/backups" >> .env
install -d -m 777 "$RUNNER_TEMP/backups/finora"
check() { if [ "$2" = "$3" ]; then echo "  ĐẠT  $1"; else echo "  HỎNG $1: mong đợi '$2', nhận '$3'"; docker compose logs backup; exit 1; fi; }
db() { docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U finora -d finora -qAt "$@"; }
restore() { docker compose exec -T -e FINORA_CONFIRM=yes backup restore "$@"; }

docker compose up -d --wait postgres 2> /dev/null
find backend/src/main/resources/db/migration -name 'V*.sql' | sort -V | xargs cat | db > /dev/null
db -c "INSERT INTO users (email, password_hash, full_name) VALUES ('a@example.com', 'x', 'A')" \
    -c "INSERT INTO wallets (user_id, name, type) SELECT id, 'Truoc', 'CASH' FROM users"
docker compose up -d --wait 2> /dev/null
sleep 5
docker compose exec -T backup backup > /dev/null
name=$(restore list | tail -1)
check "File nằm trong thư mục trên máy" yes "$([ -s "$RUNNER_TEMP/backups/finora/$name" ] && echo yes)"
check "Thử khôi phục" "Bản sao lưu có 1 tài khoản, 1 ví, 0 giao dịch; số dư khớp sổ cái" "$(restore drill | tail -1)"
check "Thử xong không để lại database" 0 "$(db -c "SELECT count(*) FROM pg_database WHERE datname LIKE 'finora_%'")"
db -c "UPDATE wallets SET name = 'Sau'"

docker compose exec -T postgres psql -U finora -d finora -qAt -c "SELECT pg_sleep(8)" > /dev/null &
sleep 2
if restore replace "$name" > /dev/null 2>&1; then code=0; else code=$?; fi
check "Backend đang chạy thì không cho thay" 1 "$code"
wait
restore replace "$name" > /dev/null
check "Khôi phục đúng dữ liệu" Truoc "$(db -c "SELECT name FROM wallets")"
check "Dữ liệu cũ vẫn giữ lại" 1 "$(db -c "SELECT count(*) FROM pg_database WHERE datname LIKE 'finora_old_%'")"
if restore replace khong-co > /dev/null 2>&1; then code=0; else code=$?; fi
check "Tên bản không có thì báo lỗi" 2 "$code"
echo "TẤT CẢ ĐỀU ĐẠT"
