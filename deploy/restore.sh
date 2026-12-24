#!/bin/bash
# Khôi phục từ bản sao lưu.
#   ./restore.sh list               xem các bản sao lưu
#   ./restore.sh drill [bản]        diễn tập: khôi phục vào database tạm, kiểm tra rồi xoá; không đụng dữ liệu đang chạy
#   ./restore.sh replace <bản>      thay dữ liệu đang chạy bằng bản sao lưu; dữ liệu hiện tại được giữ ở database khác tên
# <bản> dạng daily/finora-20261224-020000.dump. Bỏ trống ở drill thì lấy bản mới nhất.
set -euo pipefail
cd "$(dirname "$0")"

compose() { docker compose --env-file "${FINORA_ENV_FILE:-.env}" "$@"; }
sql() { compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -qAt "$@"; }
backups() { compose exec -T backup sh -c 'rclone lsf --recursive --files-only "remote:$BACKUP_BUCKET"' | sort -t- -k2; }

# Khôi phục bản $1 vào database mới $2 rồi kiểm tra số dư từng ví có khớp sổ cái không
load() {
    sql -c "CREATE DATABASE $2 OWNER finora" -c "REVOKE CONNECT ON DATABASE $2 FROM PUBLIC"
    compose exec -T backup sh -c 'rclone cat "remote:$BACKUP_BUCKET/$0"' "$1" |
        compose exec -T postgres pg_restore -U postgres --dbname="$2" --role=finora --no-owner --exit-on-error
    local wrong
    wrong=$(sql -d "$2" -c "SELECT count(*) FROM (SELECT w.id FROM wallets w LEFT JOIN ledger_entries l ON l.wallet_id = w.id
        GROUP BY w.id HAVING w.current_balance <> COALESCE(SUM(l.amount), 0)) x")
    [ "$wrong" = 0 ] || { echo "$wrong ví có số dư không khớp sổ cái, dừng lại" >&2; return 1; }
    sql -d "$2" -c "SELECT 'Bản sao lưu có ' || (SELECT count(*) FROM users) || ' tài khoản, ' || (SELECT count(*) FROM wallets)
        || ' ví, ' || (SELECT count(*) FROM transactions) || ' giao dịch; số dư khớp sổ cái'"
}

exists() {
    local all
    all=$(backups)
    grep -Fxq -- "$1" <<< "$all" || { echo "Không có bản sao lưu '$1'. Xem: ./restore.sh list" >&2; exit 2; }
}

stamp=$(date +%Y%m%d%H%M%S)
case ${1:-} in
list) backups ;;
drill)
    from=${2:-$(backups | tail -1)}
    exists "$from"
    trap 'sql -c "DROP DATABASE IF EXISTS finora_drill_$stamp"' EXIT
    echo "Diễn tập với $from"
    load "$from" "finora_drill_$stamp"
    ;;
replace)
    exists "${2:?Thiếu tên bản sao lưu}"
    if [ "${FINORA_CONFIRM:-}" != yes ]; then
        read -rp "Thay toàn bộ dữ liệu đang chạy bằng $2? Gõ 'yes' để tiếp tục: " answer
        [ "$answer" = yes ] || exit 1
    fi
    # Khôi phục xong và kiểm tra đạt rồi mới dừng app để đổi tên
    load "$2" "finora_new_$stamp"
    compose stop backend backup
    sql -c "ALTER DATABASE finora RENAME TO finora_old_$stamp" -c "ALTER DATABASE finora_new_$stamp RENAME TO finora"
    compose up --detach --wait backend backup
    echo "Đã khôi phục. Dữ liệu cũ nằm ở database finora_old_$stamp; chắc chắn không cần nữa thì xoá:"
    echo "  docker compose exec postgres dropdb -U postgres finora_old_$stamp"
    ;;
*)
    sed -n '2,7s/^# \{0,1\}//p' "$0"
    exit 2
    ;;
esac
