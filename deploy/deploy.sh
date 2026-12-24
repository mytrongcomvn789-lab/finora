#!/bin/bash
# Đưa một phiên bản lên server: deploy.sh <mã commit đủ 40 ký tự trên main>
# GitHub Actions gọi file này qua SSH; khoá SSH đó chỉ chạy được đúng file này (docs/DEPLOYMENT.md).
set -euo pipefail

main() {
    cd "$(dirname "$(readlink -f "$0")")"
    local sha=${1:-${SSH_ORIGINAL_COMMAND:-}}
    [[ $sha =~ ^[0-9a-f]{40}$ ]] || { echo "Cần mã commit đủ 40 ký tự" >&2; exit 2; }

    exec 9> /tmp/finora-deploy.lock
    flock -n 9 || { echo "Đang có một lần deploy khác chạy" >&2; exit 1; }

    git fetch --quiet origin main
    git merge-base --is-ancestor "$sha" origin/main || { echo "Commit $sha không nằm trên main" >&2; exit 2; }
    git -c advice.detachedHead=false checkout --quiet "$sha"
    exec ./release.sh "$sha"
}

# Gói trong hàm để bash đọc hết file trước khi git thay chính file này
main "$@"
