#!/bin/bash
# Sao lưu database lên kho lưu trữ ngoài server. In ra tên bản sao lưu. Chạy tay: docker compose exec backup backup
set -euo pipefail

name="finora-$(date +%Y%m%d-%H%M%S).dump"
file=$(mktemp)
trap 'rm -f "$file"' EXIT

# Không chép phiên đăng nhập: khôi phục thì ai cũng đăng nhập lại, và lộ bản sao lưu cũng không lộ phiên đang dùng
pg_dump --format=custom --no-owner --no-privileges \
    --exclude-table-data='spring_session*' --exclude-table-data='password_reset_tokens' --file="$file"
pg_restore --list "$file" > /dev/null

rclone copyto "$file" "remote:$BACKUP_BUCKET/daily/$name"
size=$(rclone lsf --format s "remote:$BACKUP_BUCKET/daily/$name")
[ "$size" = "$(stat -c %s "$file")" ] || { echo "Bản sao lưu trên kho không đủ dung lượng" >&2; exit 1; }
if [ "$(date +%d)" = 01 ]; then rclone copyto "$file" "remote:$BACKUP_BUCKET/monthly/$name"; fi

# Chỉ dọn bản cũ sau khi bản mới đã lên kho
rclone delete --min-age 30d "remote:$BACKUP_BUCKET/daily"
rclone delete --min-age 365d "remote:$BACKUP_BUCKET/monthly" 2> /dev/null || true

echo "$name"
