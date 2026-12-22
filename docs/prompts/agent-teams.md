# Agent team và sub-agent cho Finora

Tài liệu này mô tả cách phát triển nhiều tính năng song song bằng agent team, kèm các prompt mẫu. Thay phần trong `[ngoặc vuông]` trước khi gửi.

## Mô hình

```mermaid
flowchart TD
    U[Bạn] --> L[Trưởng nhóm: phiên chính, nhánh main]
    L --> A[feature-lead A<br/>worktree budget]
    L --> B[feature-lead B<br/>worktree savings]
    A --> A1[backend-dev]
    A --> A2[frontend-dev]
    A --> A3[qa-tester]
    A --> A4[finance-reviewer]
    B --> B1[backend-dev]
    B --> B2[frontend-dev]
    B --> B3[qa-tester]
    B --> B4[finance-reviewer]
```

| Tầng | Ai | Trách nhiệm |
|---|---|---|
| 1 | Trưởng nhóm (phiên chính) | Chia việc, tạo worktree, giữ file dùng chung, merge |
| 2 | `feature-lead`, mỗi người một tính năng | Làm trọn tính năng trong worktree và nhánh riêng |
| 3 | Sub-agent của từng `feature-lead` | Làm từng phần việc chuyên môn |

Các tính năng chạy song song với nhau. Trong một tính năng, sub-agent chạy lần lượt, vì thành viên của đội không được chạy sub-agent nền.

## Chọn cách nào

| Tình huống | Nên dùng |
|---|---|
| Việc nhỏ, hoặc các phần phụ thuộc nhau | Phiên chính |
| Một việc độc lập, chỉ cần nhận lại kết quả | Một sub-agent |
| Từ 2 tính năng độc lập trở lên, cần làm song song | Agent team với worktree (Đội 1) |
| Soát lỗi, điều tra hoặc so sánh từ nhiều góc | Agent team chỉ đọc (Đội 2, 3, 4) |

Với Finora, giai đoạn 1 đến 3 nên làm tuần tự, vì mọi thứ dựa vào xác thực, ví và sổ cái. Đội 1 hợp từ giai đoạn 5, ví dụ ngân sách và mục tiêu tiết kiệm.

## Các vai trò

Định nghĩa trong `.claude/agents/`.

| Agent | Việc | Được sửa |
|---|---|---|
| `feature-lead` | Phụ trách trọn một tính năng, điều phối sub-agent | Worktree của mình, trong các thư mục được giao |
| `backend-dev` | Viết backend cho một module | `backend/`, trong module được giao |
| `frontend-dev` | Viết giao diện cho một tính năng | `frontend/`, trong tính năng được giao |
| `qa-tester` | Kiểm thử theo PRD, viết test còn thiếu | Chỉ file test |
| `finance-reviewer` | Soát lỗi tiền và cô lập dữ liệu | Không sửa gì |
| `researcher` | Tìm hiểu, so sánh lựa chọn | Không sửa gì |

## Bật agent team

Tính năng này đang thử nghiệm và mặc định tắt. Khi cần, thêm vào `.claude/settings.local.json` (file này không đưa lên GitHub), rồi mở phiên mới bằng lệnh `claude` trong terminal:

```json
{
  "env": {
    "CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS": "1"
  }
}
```

Dùng xong nên đổi về `"0"`: khi đang bật, Claude có thể tự lập đội dù bạn không yêu cầu.

Giới hạn cần biết:

- **Tốn token**: mỗi `feature-lead` và mỗi sub-agent có ngữ cảnh riêng. Bắt đầu với 2 tính năng, không nên quá 3.
- **Không tự tách thư mục**: Claude Code không tự tạo worktree cho thành viên của đội. Việc tách dựa vào worktree do trưởng nhóm tạo và chỉ dẫn dùng đường dẫn tuyệt đối, không phải khoá kỹ thuật. Trưởng nhóm phải kiểm tra lại trước khi merge.
- **Thoát phiên thì các thành viên dừng.** Phần đã commit trong worktree vẫn còn.
- **Trên Windows**, các thành viên chạy chung một cửa sổ terminal. Chia nhiều khung cần tmux trong WSL.
- **Thành viên không thấy cuộc trò chuyện trước đó**, nên prompt giao việc phải đủ thông tin.

## Quy trình worktree

Worktree của đội đặt trong `.claude/worktrees/` (đã có trong `.gitignore`), không đặt ở `../`. Nằm trong thư mục dự án thì agent ít bị hỏi quyền truy cập hơn.

Tạo, từ thư mục chính, khi `main` đã sạch và cập nhật:

```bash
git worktree add -b feature/budget .claude/worktrees/budget main
git worktree add -b feature/savings .claude/worktrees/savings main
```

Sau khi tạo:

- Chép `.env` vào từng worktree, vì git không mang theo file này. Lệnh chép kèm đổi cổng có sẵn trong `README.md`, mục "Chạy nhiều bản cùng lúc".
- Chạy `pnpm install` trong `frontend/` của từng worktree.
- Đổi cổng và tên project Docker Compose trong `.env` của từng worktree, để không tranh cổng và không dùng chung database.
- Mở từng bản bằng `http://<tên>.localhost:<cổng>`, không dùng `localhost`, để không mất phiên đăng nhập của nhau.

Merge **lần lượt từng nhánh**, chạy lại toàn bộ test sau mỗi lần:

```bash
git push -u origin feature/budget   # rồi mở pull request, chờ GitHub Actions đạt, squash merge
# cập nhật nhánh tiếp theo theo main mới, Actions đạt rồi mới merge tiếp
(cd .claude/worktrees/budget && docker compose down -v)   # xoá database của worktree này
rm -rf .claude/worktrees/budget/frontend/node_modules     # Windows: không xoá trước thì Git để sót thư mục
git worktree remove .claude/worktrees/budget
git branch -d feature/budget
```

`git worktree remove` từ chối xoá khi còn thay đổi chưa commit. Khi đó phải xem lại, không dùng `--force`.

**Đã chạy thử ngày 22/12/2026 (G1-11):** thư mục chính và một worktree chạy cùng lúc, database và phiên đăng nhập tách biệt.

## Quy tắc chung

1. Mỗi tính năng một worktree, một nhánh, một `feature-lead`.
2. Trưởng nhóm giữ các file dùng chung: `CLAUDE.md`, `.claude/`, `docs/`, `docker-compose.yml`, `build.gradle.kts`, `package.json`, `backend/.../common/`, service sổ cái, `frontend/src/lib/`, `frontend/src/components/ui/`.
3. Thay đổi ở file dùng chung làm trong một pull request riêng và merge vào `main` **trước khi** tạo worktree. Phát sinh giữa chừng thì trưởng nhóm sửa qua pull request riêng, rồi các nhánh merge `main` vào.
4. Trưởng nhóm cấp số migration Flyway trước, không trùng nhau giữa các nhánh.
5. Hợp đồng API được chốt trước khi giao việc.
6. `feature-lead` commit trên nhánh của mình. Chỉ trưởng nhóm được merge, và chỉ merge hay push khi bạn đã duyệt.

---

## Đội 1: Làm nhiều tính năng song song

```
Lập một agent team để làm song song các tính năng: [ngân sách (PRD §9)] và [mục tiêu tiết kiệm (PRD §10)].

Làm theo quy trình trong docs/prompts/agent-teams.md. Bạn là trưởng nhóm.

Bước 1, chuẩn bị rồi DỪNG chờ tôi duyệt:
- Kiểm tra các tính năng có thật sự độc lập không. Nếu không, nói rõ và đề xuất thứ tự làm tuần tự.
- Liệt kê file dùng chung cần sửa trước, hợp đồng API còn thiếu, số migration cấp cho từng tính năng, và thư mục mỗi tính năng được sửa.

Bước 2, sau khi tôi duyệt:
- Sửa và commit phần dùng chung trên main.
- Tạo cho mỗi tính năng một worktree trong .claude/worktrees/ và một nhánh feature/<tên>.
- Tạo cho mỗi tính năng một thành viên dùng agent type feature-lead. Giao đủ: tính năng, mục PRD, đường dẫn tuyệt đối của worktree, tên nhánh, thư mục được sửa, số migration, hợp đồng API. Mỗi feature-lead dùng sub-agent của riêng mình để làm.
- Các feature-lead nhắn trực tiếp cho nhau khi phần việc ảnh hưởng tới nhau.

Bước 3, khi tất cả đã xong:
- Kiểm tra mỗi nhánh chỉ sửa đúng phạm vi: git diff --stat main...feature/<tên>. Kiểm tra thư mục chính không bị sửa nhầm.
- Tổng hợp kết quả, lỗi còn lại và thứ tự merge đề xuất. DỪNG chờ tôi duyệt.

Bước 4, sau khi tôi duyệt: mở pull request và merge lần lượt, mỗi lần chờ GitHub Actions đạt (`.claude/rules/git-workflow.md`), rồi xoá worktree và nhánh đã merge.
```

## Đội 2: Soát lỗi trước khi kết thúc một giai đoạn

Chỉ đọc, không cần worktree. Nên dùng đội này để thử agent team lần đầu.

```
Lập một agent team để soát code của [giai đoạn 3: ví và giao dịch]. Không ai được sửa code.

Tạo 3 thành viên, đều dùng agent type finance-reviewer, mỗi người một hướng:
- Số dư và sổ cái: tạo, sửa, xoá, hoàn tác, ghi đồng thời.
- Cô lập dữ liệu: tìm mọi cách người dùng A đọc hoặc sửa được dữ liệu của người dùng B.
- Thu, chi và chống trùng: số liệu bị tính sai, request gửi lặp.

Khi có kết quả, các thành viên kiểm tra chéo lỗi của nhau và cố bác bỏ những lỗi chưa đủ bằng chứng. Tổng hợp cho tôi danh sách lỗi còn đứng vững, nặng nhất trước.
```

## Đội 3: Tìm nguyên nhân một lỗi khó

```
Lập một agent team để tìm nguyên nhân lỗi: [mô tả lỗi, cách tái hiện, kết quả mong đợi].

Tạo 3 thành viên, mỗi người theo một giả thuyết:
- [Giả thuyết 1]
- [Giả thuyết 2]
- [Giả thuyết 3]

Mỗi người tìm bằng chứng cho giả thuyết của mình và cố bác bỏ giả thuyết của người khác. Không ai sửa code. Khi đã thống nhất, báo tôi nguyên nhân, bằng chứng và cách sửa đề xuất.
```

## Đội 4: So sánh lựa chọn kỹ thuật

Chỉ dùng cho quyết định lớn, khó đảo ngược. Câu hỏi thường thì gọi riêng `researcher` là đủ.

```
Lập một agent team để giúp tôi quyết định: [câu hỏi].

Tạo một thành viên dùng agent type researcher cho mỗi lựa chọn: [A], [B], [C]. Mỗi người tìm hiểu lựa chọn của mình trong bối cảnh Finora (đọc docs/PRD.md và .claude/rules/), nêu cả điểm yếu, rồi phản biện các lựa chọn còn lại.

Tổng hợp thành một bảng so sánh và một khuyến nghị, kèm lý do. Không sửa file nào.
```

---

Nguồn, đọc ngày 22/12/2026: [Agent teams](https://code.claude.com/docs/en/agent-teams), [Sub-agents](https://code.claude.com/docs/en/sub-agents), [Worktrees](https://code.claude.com/docs/en/worktrees). Agent team còn thử nghiệm nên cách bật và giới hạn có thể thay đổi. Mô hình 3 tầng ở trên chưa được chạy thử trong dự án này.
