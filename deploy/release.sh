#!/bin/bash
# Chạy phiên bản backend <tag> với các file trong thư mục này. Lỗi thì quay về phiên bản đang chạy trước đó.
set -euo pipefail
cd "$(dirname "$0")"

tag=$1
env_file=${FINORA_ENV_FILE:-.env}
compose() { docker compose --env-file "$env_file" "$@"; }
set_tag() { sed -i "s/^IMAGE_TAG=.*/IMAGE_TAG=$1/" "$env_file"; }
start() { compose up --detach --wait --wait-timeout 240 --remove-orphans; }

grep -q '^IMAGE_TAG=' "$env_file" || { echo "$env_file thiếu dòng IMAGE_TAG=" >&2; exit 2; }
previous=$(sed -n 's/^IMAGE_TAG=//p' "$env_file")

echo "== Tải phiên bản $tag"
IMAGE_TAG=$tag compose config --quiet
IMAGE_TAG=$tag compose pull --quiet --policy missing --ignore-buildable
IMAGE_TAG=$tag compose build --quiet backup

if [ -n "$previous" ]; then
    echo "== Sao lưu trước khi đổi phiên bản"
    # Phiên bản mới có thể đổi cấu trúc database. Không sao lưu được thì dừng, bản cũ vẫn chạy
    compose exec -T backup backup
fi

echo "== Khởi động"
set_tag "$tag"
if ! start; then
    echo "== KHÔNG CHẠY ĐƯỢC. Log của backend:" >&2
    compose logs --tail 60 --no-log-prefix backend >&2 || true
    set_tag "$previous"
    if [ -n "$previous" ]; then
        echo "== Quay về phiên bản $previous" >&2
        start >&2
    fi
    exit 1
fi
# File cấu hình đổi thì Caddy không tự đọc lại
compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile 2> /dev/null
docker image prune --all --force --filter until=720h > /dev/null
echo "== Xong: đang chạy $tag"
