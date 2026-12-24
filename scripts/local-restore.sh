#!/bin/bash
# Khôi phục dữ liệu trên máy phát triển, chạy trong container backup:
#   docker compose exec backup restore list            xem các bản sao lưu
#   docker compose exec backup restore drill [bản]     thử khôi phục vào database tạm rồi xoá, không đụng dữ liệu đang dùng
#   docker compose exec backup restore replace <bản>   thay dữ liệu đang dùng bằng bản sao lưu (tắt backend trước)
# <bản> dạng daily/finora-20261224-020000.dump. Trên server thì dùng deploy/restore.sh.
set -euo pipefail

db=$PGDATABASE
sql() { psql -v ON_ERROR_STOP=1 -qAt "$@"; }
backups() { (cd "$BACKUP_BUCKET" && find . -name 'finora-*.dump' | sed 's|^\./||' | sort -t- -k2); }
find_backup() { [ -f "$BACKUP_BUCKET/$1" ] || { echo "Không có bản sao lưu '$1'. Xem: docker compose exec backup restore list" >&2; exit 2; }; }

# Khôi phục bản $1 vào database mới $2 rồi kiểm tra số dư từng ví có khớp sổ cái không
load() {
    sql -d postgres -c "CREATE DATABASE $2"
    pg_restore --dbname="$2" --no-owner --exit-on-error "$BACKUP_BUCKET/$1"
    local wrong
    wrong=$(sql -d "$2" -c "SELECT count(*) FROM (SELECT w.id FROM wallets w LEFT JOIN ledger_entries l ON l.wallet_id = w.id
        GROUP BY w.id HAVING w.current_balance <> COALESCE(SUM(l.amount), 0)) x")
    [ "$wrong" = 0 ] || { echo "$wrong ví có số dư không khớp sổ cái, dừng lại" >&2; return 1; }
    sql -d "$2" -c "SELECT 'Bản sao lưu có ' || (SELECT count(*) FROM users) || ' tài khoản, ' || (SELECT count(*) FROM wallets)
        || ' ví, ' || (SELECT count(*) FROM transactions) || ' giao dịch; số dư khớp sổ cái'"
}

stamp=$(date +%Y%m%d%H%M%S)
case ${1:-} in
list) backups ;;
drill)
    from=${2:-$(backups | tail -1)}
    find_backup "$from"
    trap 'sql -d postgres -c "DROP DATABASE IF EXISTS ${db}_drill_$stamp"' EXIT
    echo "Thử khôi phục $from"
    load "$from" "${db}_drill_$stamp"
    ;;
replace)
    find_backup "${2:?Thiếu tên bản sao lưu}"
    # Đổi tên database không làm được khi backend còn kết nối; tự ngắt thì backend sẽ kết nối lại ngay
    [ "$(sql -d postgres -c "SELECT count(*) FROM pg_stat_activity WHERE datname = '$db'")" = 0 ] ||
        { echo "Database đang được dùng. Tắt backend (Ctrl + C) và phần mềm xem database rồi chạy lại." >&2; exit 1; }
    if [ "${FINORA_CONFIRM:-}" != yes ]; then
        read -rp "Thay toàn bộ dữ liệu đang dùng bằng $2? Gõ 'yes' để tiếp tục: " answer
        [ "$answer" = yes ] || exit 1
    fi
    load "$2" "${db}_new_$stamp"
    sql -d postgres -c "ALTER DATABASE $db RENAME TO ${db}_old_$stamp" -c "ALTER DATABASE ${db}_new_$stamp RENAME TO $db"
    echo "Đã khôi phục. Bật lại backend rồi đăng nhập lại. Dữ liệu cũ vẫn còn trong database ${db}_old_$stamp."
    ;;
*)
    sed -n '2,6s/^# \{0,1\}//p' "$0"
    exit 2
    ;;
esac
