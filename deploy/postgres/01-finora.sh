#!/bin/bash
# Chạy một lần khi tạo database lần đầu. Backend dùng tài khoản thường, không phải tài khoản quản trị của PostgreSQL.
psql -v ON_ERROR_STOP=1 -v password="$FINORA_DB_PASSWORD" -U postgres <<'SQL'
CREATE ROLE finora LOGIN PASSWORD :'password';
CREATE DATABASE finora OWNER finora;
REVOKE CONNECT ON DATABASE finora FROM PUBLIC;
SQL
