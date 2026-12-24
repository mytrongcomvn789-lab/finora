FROM rclone/rclone:1.76.1 AS rclone

# Cùng phiên bản với database, vì pg_dump phải không cũ hơn server
FROM postgres:17.12
COPY --from=rclone /usr/local/bin/rclone /usr/local/bin/
COPY --from=rclone /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/
COPY --chmod=755 backup.sh /usr/local/bin/backup
COPY --chmod=755 schedule.sh /usr/local/bin/schedule
USER postgres
ENV TZ=Asia/Ho_Chi_Minh RCLONE_CONFIG=/tmp/rclone.conf
ENTRYPOINT []
CMD ["schedule"]
HEALTHCHECK --interval=60s --start-period=5s CMD test ! -e /tmp/backup-failed
