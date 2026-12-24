# Triển khai và vận hành Finora

Tài liệu cho người quản lý server. Phần 1–6 làm một lần; phần 7 trở đi dùng hằng ngày.

```
Trình duyệt ──► Vercel (frontend, example.com) ──► Caddy trên VPS (api.example.com, HTTPS) ──► backend ──► PostgreSQL
                                                                              sao lưu mỗi đêm ──► Cloudflare R2
```

Mọi thứ trên server nằm trong thư mục [`deploy/`](../deploy) và chạy bằng Docker Compose. Trong tài liệu này, thay `example.com` bằng tên miền của bạn và `SERVER_IP` bằng địa chỉ IP của server.

## 1. Chuẩn bị tài khoản

| Cần | Yêu cầu | Ghi lại |
|---|---|---|
| VPS | Ubuntu 24.04, chip x86-64 (không phải ARM), RAM từ 2 GB, ổ đĩa từ 20 GB, đặt ở Singapore hoặc Việt Nam | Địa chỉ IP |
| Tên miền | Nhà cung cấp nào cũng được, miễn sửa được bản ghi DNS | |
| Gửi email | Resend hoặc Brevo; thêm tên miền và khai báo các bản ghi DNS họ yêu cầu, nếu không thư sẽ vào mục rác | Máy chủ SMTP, tên đăng nhập, mật khẩu |
| Cloudflare R2 | Tạo bucket `finora-backups` ở chế độ riêng tư; tạo API token quyền **Object Read & Write**, chỉ cho bucket này | Endpoint, Access Key ID, Secret Access Key |
| healthchecks.io (nên có) | Tạo một check chu kỳ 1 ngày, thời gian chờ thêm 3 giờ | Địa chỉ ping |

healthchecks.io gửi email cho bạn khi sao lưu ngừng chạy. Không có nó thì bạn phải tự nhớ kiểm tra.

## 2. DNS

| Bản ghi | Tên | Trỏ tới |
|---|---|---|
| `A` | `api` | `SERVER_IP` |
| Theo hướng dẫn của Vercel | `@` (và `www`) | Vercel, mục Settings → Domains của project `finora` |

Nếu DNS nằm ở Cloudflare thì để `api` ở chế độ **DNS only** (đám mây xám), để Caddy tự lấy được chứng chỉ HTTPS.

## 3. Cài server

Đăng nhập bằng `root` (`ssh root@SERVER_IP`) rồi chạy từng khối:

```bash
# Cập nhật, tự vá lỗi bảo mật, tường lửa chỉ mở SSH và web
apt update && apt -y upgrade && apt -y install git ufw unattended-upgrades
ufw allow OpenSSH && ufw allow 80/tcp && ufw allow 443 && ufw --force enable

# 2 GB bộ nhớ phụ trên ổ đĩa, phòng lúc RAM đầy
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab

# Docker, tài khoản riêng để chạy Finora, mã nguồn
curl -fsSL https://get.docker.com | sh
adduser --disabled-password --gecos '' finora && usermod -aG docker finora
install -d -o finora -g finora /opt/finora
sudo -u finora git clone https://github.com/mytrongcomvn789-lab/finora.git /opt/finora
```

Khi đã đăng nhập được bằng khoá SSH, tắt đăng nhập bằng mật khẩu. Giữ cửa sổ cũ mở và thử đăng nhập ở cửa sổ mới trước khi đóng:

```bash
echo 'PasswordAuthentication no' > /etc/ssh/sshd_config.d/00-finora.conf && systemctl reload ssh
```

## 4. Cấu hình

```bash
sudo -iu finora
cd /opt/finora/deploy
cp .env.example .env && chmod 600 .env
openssl rand -hex 32     # chạy 3 lần cho POSTGRES_ADMIN_PASSWORD, DB_PASSWORD, PROXY_SHARED_SECRET
nano .env
docker compose config --quiet   # chỉ được báo thiếu IMAGE_TAG
```

`APP_BASE_URL` là địa chỉ trang web (`https://example.com`), không có dấu `/` ở cuối. Mật khẩu database chỉ có tác dụng ở lần chạy đầu, đổi sau đó thì xem mục 9.

Trên Vercel, project `finora` → Settings → Environment Variables, môi trường **Production**:

| Biến | Giá trị |
|---|---|
| `BACKEND_URL` | `https://api.example.com` |
| `PROXY_SHARED_SECRET` | giống hệt trong `deploy/.env` |

## 5. Nối GitHub với server

Tạo khoá SSH chỉ dùng để deploy. Trên server, vẫn là tài khoản `finora`:

```bash
ssh-keygen -t ed25519 -N '' -C github-deploy -f ~/deploy-key
mkdir -p ~/.ssh && chmod 700 ~/.ssh
echo "command=\"/opt/finora/deploy/deploy.sh\",restrict $(cat ~/deploy-key.pub)" >> ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
cat ~/deploy-key         # dán vào DEPLOY_SSH_KEY bên dưới, rồi xoá: rm ~/deploy-key ~/deploy-key.pub
```

Nhờ phần `command=...`, lộ khoá này thì kẻ gian cũng chỉ deploy lại được một commit có trên `main`, không vào được server.

Trên GitHub: Settings → Environments → **New environment** tên `production`, rồi thêm:

| Loại | Tên | Giá trị |
|---|---|---|
| Secret | `DEPLOY_SSH_KEY` | nội dung `~/deploy-key`, gồm cả dòng đầu và dòng cuối |
| Secret | `VERCEL_TOKEN` | tạo ở Vercel → Account Settings → Tokens |
| Variable | `DEPLOY_HOST` | `SERVER_IP` |
| Variable | `DEPLOY_USER` | `finora` |
| Variable | `DEPLOY_KNOWN_HOSTS` | kết quả của `ssh-keyscan -t ed25519 SERVER_IP` |
| Variable | `VERCEL_ORG_ID`, `VERCEL_PROJECT_ID` | `orgId` và `projectId` trong `frontend/.vercel/project.json` trên máy bạn |

Ở mục **Deployment branches** của environment, chọn chỉ cho phép `main`.

## 6. Deploy lần đầu

GitHub → Actions → **Deploy** → **Run workflow**. Lần đầu, bước `backend` có thể báo `denied` vì GitHub để gói Docker mới ở chế độ riêng tư: vào trang cá nhân → Packages → `finora-backend` → Package settings → đổi thành **Public** (image chỉ chứa mã nguồn vốn đã công khai, không có mật khẩu), rồi bấm **Re-run failed jobs**.

Kiểm tra sau khi xong:

1. `https://api.example.com/api/v1/auth/csrf` mở ra trang trắng, trình duyệt không cảnh báo chứng chỉ và không báo lỗi.
2. Mở `https://example.com`, đăng ký, tạo ví, ghi một giao dịch, xuất một file PDF.
3. Thử "Quên mật khẩu", thư phải vào hộp thư chính.
4. Trên server: `docker compose exec backup backup`, rồi `./restore.sh drill` phải báo số dư khớp sổ cái.

## 7. Deploy bản mới

Merge vào `main`, chờ CI xanh, rồi chạy lại workflow **Deploy**. Trình tự: đóng gói → sao lưu database → đổi backend → đổi frontend. Backend khởi động mất khoảng nửa phút, trong lúc đó request được giữ chờ. Bản mới không chạy được thì server tự quay về bản cũ và workflow báo đỏ.

Quay về bản cũ bằng tay:

- Backend: trên server, `./deploy.sh <mã commit đủ 40 ký tự>`. Cấu trúc database không quay lui theo. Bản cũ thường vẫn chạy được, trừ khi migration mới đã xoá hoặc đổi tên cột mà bản cũ cần.
- Frontend: Vercel → Deployments → bản cũ → **Instant Rollback**.

## 8. Sao lưu và khôi phục

Mỗi ngày từ 2 giờ sáng (giờ Việt Nam), database được chép lên R2; lỗi thì 10 phút sau thử lại. Giữ 30 ngày gần nhất và bản ngày 1 hằng tháng trong một năm. Phiên đăng nhập không được sao lưu, nên khôi phục xong mọi người phải đăng nhập lại.

Chạy trong `/opt/finora/deploy`:

| Việc | Lệnh |
|---|---|
| Xem các bản sao lưu | `./restore.sh list` |
| Sao lưu ngay | `docker compose exec backup backup` |
| **Diễn tập**, nên làm mỗi tháng; không đụng dữ liệu đang chạy | `./restore.sh drill` |
| Khôi phục thật | `./restore.sh replace daily/finora-....dump` |

`replace` kiểm tra bản sao lưu xong mới đổi, và giữ dữ liệu hiện tại ở một database khác để quay lại được. Mọi thứ ghi sau thời điểm sao lưu sẽ không còn trong app.

**Mất hẳn server:** làm lại mục 3–6 trên server mới với cùng thông tin R2, rồi chạy `./restore.sh replace` với bản mới nhất. Vì vậy hãy giữ một bản `deploy/.env` ở nơi an toàn ngoài server, ví dụ trình quản lý mật khẩu.

## 9. Việc hay gặp

Chạy trong `/opt/finora/deploy`:

| Việc | Lệnh |
|---|---|
| Xem trạng thái | `docker compose ps` |
| Xem log | `docker compose logs --since 1h backend` (hoặc `caddy`, `backup`, `postgres`) |
| Đọc lại `.env` sau khi sửa | `docker compose up -d --wait` |
| Mở `psql` | `docker compose exec postgres psql -U postgres finora` |
| Còn trống bao nhiêu ổ đĩa | `df -h /` |

- **Đổi `PROXY_SHARED_SECRET`:** sửa trên Vercel và trong `.env`, chạy `docker compose up -d --wait` rồi deploy lại frontend. Giữa hai bước, app vẫn chạy nhưng giới hạn số lần thử tính chung mọi người dùng.
- **Đổi `DB_PASSWORD`:** trong `psql` chạy `\password finora`, sửa `.env`, rồi `docker compose up -d --wait`.
- **`backup` hiện `unhealthy`:** sao lưu đang lỗi, xem `docker compose logs backup`. Thường là do sai khoá R2.
- **Không được chạy** `docker compose down -v` trên server: lệnh này xoá toàn bộ database.

## 10. Thử bộ file triển khai

`deploy/test/run.sh` dựng nguyên hệ thống này với email và kho lưu trữ giả, rồi kiểm tra HTTPS, cookie, chặn giả IP, xuất file, sao lưu, khôi phục và tự quay về bản cũ. GitHub tự chạy khi pull request đụng tới phần triển khai (workflow **Deploy check**). Sửa gì trong `deploy/` thì sửa kịch bản này theo.
