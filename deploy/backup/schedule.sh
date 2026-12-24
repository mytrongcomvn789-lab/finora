#!/bin/bash
# Mỗi ngày sao lưu một lần, từ 2 giờ sáng giờ Việt Nam (trước các tác vụ dọn dẹp lúc 3 giờ). Lỗi thì 10 phút sau thử lại.
# Khởi động lại lúc nào cũng được: có sao lưu hôm nay hay chưa thì hỏi kho lưu trữ, không nhớ trong máy.
trap 'exit 0' TERM INT

done_today() {
    [ "$last" = "$today" ] || rclone lsf "remote:$BACKUP_BUCKET/daily" --include "finora-$today-*" 2> /dev/null | grep -q .
}

last=
while true; do
    today=$(date +%Y%m%d)
    if [ "$((10#$(date +%H)))" -ge 2 ] && ! done_today; then
        if name=$(backup); then
            echo "Đã sao lưu: $name"
            rm -f /tmp/backup-failed
            last=$today
            # Dịch vụ theo dõi sẽ gửi email nếu quá một ngày không nhận được tín hiệu này
            [ -z "$BACKUP_PING_URL" ] || rclone copyurl --stdout "$BACKUP_PING_URL" > /dev/null 2>&1 || echo "Không gọi được BACKUP_PING_URL" >&2
        else
            echo "SAO LƯU THẤT BẠI, 10 phút sau thử lại" >&2
            touch /tmp/backup-failed
        fi
    else
        [ "$((10#$(date +%H)))" -lt 2 ] || { last=$today; rm -f /tmp/backup-failed; }
    fi
    sleep "${BACKUP_CHECK_SECONDS:-600}" & wait $!
done
