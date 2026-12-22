# FINORA
## TÀI LIỆU YÊU CẦU SẢN PHẨM (PRD)

**Dự án:** Finora – Nền tảng quản lý tài chính cá nhân
**Phiên bản:** 1.2
**Trạng thái:** Đặc tả ban đầu, đã chốt các quyết định thiết kế (xem Phụ lục A)
**Loại sản phẩm:** Ứng dụng web
**Phạm vi MVP:** Đầy đủ các tính năng cốt lõi
**Tích hợp AI:** Để sang Giai đoạn 2
**Giao diện:** Chế độ sáng + Chế độ tối
**Thời hạn phát triển:** Không cố định; phát triển theo giai đoạn
**Ngôn ngữ chính:** Tiếng Việt
**Tiền tệ:** VND (Việt Nam Đồng)

> Quy ước: các định danh kỹ thuật (loại giao dịch `INCOME`, `EXPENSE`, `TRANSFER`, `ADJUSTMENT`, tên bảng, endpoint API, tên công nghệ) giữ nguyên tiếng Anh.

---

# PHẦN I. TỔNG QUAN SẢN PHẨM

## 1. Tầm nhìn sản phẩm

Finora là nền tảng quản lý tài chính cá nhân, giúp người dùng kiểm soát dòng tiền, theo dõi thu nhập, quản lý chi tiêu, lập ngân sách và xây dựng mục tiêu tiết kiệm trên một hệ thống duy nhất.

Finora không chỉ là ứng dụng ghi chép thu chi mà còn là công cụ giúp người dùng hiểu rõ tình hình tài chính cá nhân thông qua dữ liệu và báo cáo trực quan.

### 1.1. Mục tiêu sản phẩm

- Giúp người dùng quản lý toàn bộ giao dịch thu nhập và chi tiêu.
- Theo dõi số dư của nhiều ví và tài khoản.
- Kiểm soát ngân sách theo từng danh mục.
- Xây dựng và theo dõi mục tiêu tiết kiệm.
- Theo dõi các khoản thu chi định kỳ.
- Cung cấp báo cáo và phân tích tài chính trực quan.
- Tạo trải nghiệm sử dụng đơn giản, hiện đại và dễ tiếp cận.

### 1.2. Người dùng mục tiêu

1. Sinh viên muốn quản lý tiền sinh hoạt.
2. Người mới đi làm muốn kiểm soát thu nhập và chi tiêu.
3. Nhân viên văn phòng muốn quản lý tài chính cá nhân.
4. Người muốn xây dựng thói quen tiết kiệm.

### 1.3. Giá trị mang lại

Finora giúp người dùng trả lời các câu hỏi:

- Tôi hiện có bao nhiêu tiền?
- Tháng này tôi kiếm được bao nhiêu?
- Tôi đã chi tiêu bao nhiêu?
- Danh mục nào đang tiêu tốn nhiều tiền nhất?
- Tôi có đang vượt ngân sách không?
- Tôi đã tiết kiệm được bao nhiêu?
- Tôi có đang đạt được mục tiêu tài chính không?

---

# PHẦN II. PHẠM VI SẢN PHẨM

## 2. Tính năng MVP

| ID | Module | Mức ưu tiên |
|---|---|---|
| F01 | Xác thực và quản lý người dùng | Bắt buộc |
| F02 | Tổng quan (Dashboard) | Bắt buộc |
| F03 | Quản lý ví | Bắt buộc |
| F04 | Quản lý danh mục | Bắt buộc |
| F05 | Quản lý giao dịch | Bắt buộc |
| F06 | Quản lý ngân sách | Cao |
| F07 | Mục tiêu tiết kiệm | Cao |
| F08 | Giao dịch định kỳ | Cao |
| F09 | Báo cáo và phân tích | Cao |
| F10 | Thông báo | Trung bình |
| F11 | Cài đặt và tuỳ chọn | Trung bình |

Trợ lý tài chính AI không nằm trong MVP, sẽ phát triển ở Giai đoạn 2.

## 3. Ngoài phạm vi

Chưa triển khai trong phiên bản đầu:

- Kết nối trực tiếp tài khoản ngân hàng.
- Tự động đồng bộ giao dịch ngân hàng.
- Thanh toán trực tuyến.
- Quản lý chứng khoán và đầu tư.
- Quản lý tài chính nhóm.
- Ứng dụng mobile native.
- Trợ lý tài chính AI.
- Tư vấn đầu tư tự động.
- Đa tiền tệ.
- Email thông báo và push notification (trừ email đặt lại mật khẩu, xem §4.5).

---

# PHẦN III. YÊU CẦU CHỨC NĂNG

## 4. Xác thực và quản lý người dùng

### 4.1. Đăng ký

Người dùng tạo tài khoản bằng:

- Họ và tên.
- Email.
- Mật khẩu.
- Xác nhận mật khẩu.

Kiểm tra dữ liệu:

- Email đúng định dạng.
- Email chưa được sử dụng.
- Mật khẩu tối thiểu 8 ký tự.
- Mật khẩu xác nhận phải trùng khớp.
- Không cho phép đăng ký với dữ liệu không hợp lệ.

Khi đăng ký thành công, hệ thống tạo sẵn bộ danh mục mặc định (§7) và tuỳ chọn mặc định (§14) cho người dùng.

### 4.2. Đăng nhập

- Đăng nhập bằng email và mật khẩu.
- Thông báo lỗi khi thông tin không chính xác, không tiết lộ email có tồn tại hay không.
- Quản lý phiên đăng nhập bằng session phía server (lưu trong PostgreSQL), cookie HttpOnly.
- Đăng xuất an toàn: huỷ session ngay lập tức.

### 4.3. Hồ sơ người dùng

Người dùng có thể:

- Xem thông tin cá nhân.
- Cập nhật họ tên.
- Đổi mật khẩu (phải nhập mật khẩu hiện tại; đổi xong huỷ các session khác).
- Đổi ảnh đại diện (JPG/PNG/WebP, tối đa 2 MB). Khi chưa có ảnh, hiển thị chữ cái đầu của tên.
- Cập nhật tuỳ chọn tài chính.

### 4.4. Bảo mật

- Mật khẩu được hash bằng BCrypt hoặc thuật toán an toàn tương đương.
- Không lưu mật khẩu dạng văn bản thuần.
- Mọi API (trừ đăng ký, đăng nhập, quên/đặt lại mật khẩu) yêu cầu xác thực.
- Mỗi người dùng chỉ được truy cập dữ liệu thuộc tài khoản của mình.
- Không tin `userId` gửi từ frontend; người dùng hiện tại luôn lấy từ session.

### 4.5. Quên mật khẩu

- Người dùng nhập email, hệ thống gửi email chứa liên kết đặt lại mật khẩu.
- Liên kết chỉ dùng được một lần và hết hạn sau 30 phút. Token lưu dạng hash.
- Phản hồi luôn giống nhau dù email có tồn tại hay không.
- Đặt lại mật khẩu thành công thì huỷ toàn bộ session đang có của người dùng.
- Gửi email qua dịch vụ SMTP (ví dụ Resend hoặc Brevo); thông tin kết nối lấy từ biến môi trường.

---

## 5. Tổng quan (Dashboard)

Màn hình tổng quan chính sau khi người dùng đăng nhập.

### 5.1. Thẻ tóm tắt

1. **Tổng số dư:** tổng số dư các ví đang hoạt động (gồm cả ví tiết kiệm).
2. **Tổng thu nhập:** tổng giao dịch `INCOME` trong kỳ.
3. **Tổng chi tiêu:** tổng giao dịch `EXPENSE` trong kỳ.
4. **Dòng tiền ròng:** Tổng thu nhập − Tổng chi tiêu.

Chuyển tiền giữa các ví (`TRANSFER`) và điều chỉnh số dư (`ADJUSTMENT`) không được tính là thu nhập hoặc chi tiêu.

### 5.2. Biểu đồ

- Thu nhập và chi tiêu: so sánh theo thời gian.
- Chi tiêu theo danh mục.
- Xu hướng chi tiêu theo tháng.
- Tiến độ ngân sách.

### 5.3. Giao dịch gần đây

Mỗi dòng hiển thị: tên giao dịch, số tiền, danh mục, ngày giao dịch, loại giao dịch, ví liên quan.

### 5.4. Bộ lọc

- Hôm nay.
- Tuần này (tuần bắt đầu từ thứ Hai).
- Tháng này.
- Tháng trước.
- Khoảng thời gian tuỳ chọn.

Mọi khoảng thời gian tính theo múi giờ `Asia/Ho_Chi_Minh`. Dashboard tự cập nhật theo bộ lọc.

---

## 6. Quản lý ví

Người dùng quản lý nhiều ví hoặc tài khoản tài chính.

### 6.1. Loại ví

- `CASH`: Tiền mặt.
- `BANK`: Tài khoản ngân hàng.
- `E_WALLET`: Ví điện tử.
- `SAVINGS`: Ví tiết kiệm (gắn với một mục tiêu tiết kiệm, xem §10).
- `OTHER`: Loại khác.

### 6.2. Thông tin ví

- Tên ví.
- Loại ví.
- Số dư ban đầu.
- Số dư hiện tại.
- Mô tả.
- Ngày tạo.
- Trạng thái: Đang hoạt động / Đã lưu trữ.
- Tiền tệ: luôn là VND trong MVP.

### 6.3. Thao tác

- Tạo ví.
- Cập nhật ví.
- Xem chi tiết ví (kèm lịch sử giao dịch của ví).
- Xoá ví.
- Lưu trữ và khôi phục ví.
- Điều chỉnh số dư theo số dư thực tế.

### 6.4. Quy tắc

- Không được xoá ví đã có giao dịch (ngoài giao dịch số dư đầu kỳ). Hệ thống gợi ý lưu trữ thay vì xoá. Các giao dịch đã xoá mềm không tính là "có giao dịch"; khi xoá ví, chúng bị xoá vĩnh viễn cùng ví.
- Ví đã lưu trữ không được dùng cho giao dịch mới.
- Số dư hiện tại luôn bằng tổng các bút toán sổ cái của ví (xem §8.7).
- Số dư ban đầu được ghi nhận bằng một giao dịch `ADJUSTMENT` "Số dư đầu kỳ" khi tạo ví. Sửa số dư ban đầu là sửa giao dịch này.
- Không cho phép sửa số dư trực tiếp. Muốn khớp số dư thực tế, người dùng nhập số dư thực tế và hệ thống tạo giao dịch `ADJUSTMENT` cho phần chênh lệch.
- Ví thường được phép số dư âm (xem §8.6). Riêng ví `SAVINGS` không được âm (xem §10.6).

---

## 7. Quản lý danh mục

Quản lý danh mục thu nhập và chi tiêu.

### 7.1. Danh mục chi tiêu mặc định

- Ăn uống.
- Di chuyển.
- Mua sắm.
- Giải trí.
- Nhà ở.
- Hoá đơn và tiện ích.
- Sức khoẻ.
- Giáo dục.
- Chăm sóc cá nhân.
- Khác.

### 7.2. Danh mục thu nhập mặc định

- Lương.
- Thưởng.
- Làm tự do.
- Kinh doanh.
- Thu nhập đầu tư.
- Quà tặng.
- Khác.

### 7.3. Thao tác

- Tạo danh mục.
- Cập nhật danh mục.
- Xoá danh mục.
- Lưu trữ và khôi phục danh mục.
- Xem giao dịch theo danh mục.

### 7.4. Thuộc tính

- Tên.
- Loại: `INCOME` / `EXPENSE`.
- Biểu tượng.
- Màu.
- Mô tả.
- Là mặc định.
- Trạng thái: Đang hoạt động / Đã lưu trữ.

### 7.5. Quy tắc

- Danh mục mặc định được sao chép cho từng người dùng khi đăng ký; người dùng có thể đổi tên, biểu tượng, màu.
- Không dùng danh mục thu nhập cho giao dịch chi tiêu và ngược lại.
- Danh mục đã có giao dịch chỉ được lưu trữ, không được xoá.
- Danh mục "Khác" (thu và chi) luôn tồn tại, không xoá hay lưu trữ được.
- Danh mục đã lưu trữ không dùng được cho giao dịch mới nhưng vẫn hiển thị trong lịch sử và báo cáo.

---

## 8. Quản lý giao dịch

Đây là module nghiệp vụ quan trọng nhất của Finora.

### 8.1. Loại giao dịch

**`INCOME`**: khoản tiền đi vào ví. Ví dụ: nhận lương, tiền thưởng, thu nhập làm tự do.

**`EXPENSE`**: khoản tiền đi ra khỏi ví. Ví dụ: mua thức ăn, thanh toán hoá đơn, mua sắm.

**`TRANSFER`**: chuyển tiền giữa hai ví của cùng một người dùng. Ví dụ: rút tiền ngân hàng ra tiền mặt, nạp tiền vào ví điện tử, góp tiền vào ví tiết kiệm.

**`ADJUSTMENT`**: điều chỉnh số dư ví, gồm số dư đầu kỳ và chênh lệch khi đối chiếu với số dư thực tế. Số tiền có dấu (dương là tăng, âm là giảm).

`TRANSFER` và `ADJUSTMENT` không được tính vào tổng thu nhập, tổng chi tiêu hay ngân sách.

### 8.2. Trường dữ liệu

- ID.
- User ID.
- Loại giao dịch.
- Ví (với `TRANSFER` là ví nguồn).
- Ví đích (chỉ với `TRANSFER`).
- Danh mục (bắt buộc với `INCOME`/`EXPENSE`; để trống với `TRANSFER`/`ADJUSTMENT`).
- Số tiền.
- Tên giao dịch (ngắn; bỏ trống thì lấy tên danh mục).
- Ghi chú (tuỳ chọn).
- Ngày giao dịch (chỉ ngày, không có giờ).
- Mã yêu cầu phía client (chống gửi lặp, xem §8.8).
- Ngày tạo, ngày cập nhật, ngày xoá (xoá mềm).

### 8.3. Thao tác

- Tạo, sửa, xoá, xem chi tiết giao dịch.
- Hoàn tác xoá.
- Tìm kiếm, lọc, sắp xếp.

### 8.4. Bộ lọc

- Khoảng thời gian.
- Loại giao dịch.
- Ví.
- Danh mục.
- Khoảng số tiền.
- Từ khoá (tìm trong tên và ghi chú).

### 8.5. Quy tắc nghiệp vụ

1. Số tiền phải lớn hơn 0 (trừ `ADJUSTMENT`, có thể âm nhưng khác 0).
2. Số tiền dùng kiểu thập phân chính xác (`BigDecimal` / `NUMERIC`). VND nhập là số nguyên.
3. Giao dịch phải thuộc người dùng hiện tại.
4. Ví và danh mục phải thuộc cùng người dùng.
5. `EXPENSE` phải dùng danh mục loại `EXPENSE`.
6. `INCOME` phải dùng danh mục loại `INCOME`.
7. `TRANSFER` phải có ví nguồn và ví đích khác nhau.
8. Ví nguồn và ví đích phải thuộc cùng một người dùng.
9. `TRANSFER` và `ADJUSTMENT` không có danh mục.
10. Sửa giao dịch (kể cả đổi loại, đổi ví, đổi số tiền) phải cập nhật chính xác số dư các ví bị ảnh hưởng.
11. Xoá giao dịch phải hoàn nguyên ảnh hưởng của nó lên số dư; hoàn tác xoá phải áp dụng lại.
12. Mọi thao tác tạo, sửa, xoá giao dịch được xử lý trong một database transaction.
13. Không được tạo giao dịch mới trên ví hoặc danh mục đã lưu trữ.
14. Ngày giao dịch không được ở tương lai so với hôm nay theo giờ `Asia/Ho_Chi_Minh`.

### 8.6. Số dư không đủ

Trong MVP:

- Cho phép số dư ví âm (trừ ví `SAVINGS`, xem §10.6).
- Hiển thị cảnh báo khi số dư âm.
- Không chặn giao dịch chi tiêu hoặc chuyển tiền vì thiếu số dư.

Lý do: hệ thống phải phản ánh được các khoản chi vượt số tiền hiện có hoặc giao dịch ghi nhận hồi tố.

### 8.7. Sổ cái và số dư

- Mỗi giao dịch sinh ra các bút toán có dấu trong bảng `ledger_entries`:
  - `INCOME`: +số tiền vào ví.
  - `EXPENSE`: −số tiền khỏi ví.
  - `TRANSFER`: −số tiền khỏi ví nguồn, +số tiền vào ví đích.
  - `ADJUSTMENT`: ±số tiền vào ví.
- Số dư hiện tại của ví lưu sẵn để đọc nhanh, nhưng phải luôn bằng tổng bút toán của ví đó.
- Khi tạo, sửa, xoá giao dịch: xoá các bút toán cũ, tạo bút toán mới và cập nhật số dư trong cùng một database transaction. Khoá các ví liên quan theo thứ tự ID để tránh deadlock.
- Giao dịch đã xoá mềm không có bút toán.

### 8.8. Chống ghi nhận trùng

- Khi tạo giao dịch hoặc đóng góp tiết kiệm, client gửi kèm một mã yêu cầu duy nhất (UUID).
- Mã này là duy nhất theo từng người dùng. Nếu request bị gửi lặp, hệ thống trả về bản ghi đã tạo, không tạo bản ghi mới.

### 8.9. Xoá mềm và hoàn tác

- Xoá giao dịch là xoá mềm: giao dịch bị ẩn khỏi mọi danh sách, báo cáo và không còn ảnh hưởng số dư.
- Sau khi xoá, giao diện hiển thị lựa chọn "Hoàn tác" trong 10 giây.
- Giao dịch đã xoá mềm được xoá vĩnh viễn sau 30 ngày.
- Hoàn tác vẫn được phép khi ví hoặc danh mục của giao dịch đã bị lưu trữ, vì hoàn tác không phải tạo giao dịch mới. Hoàn tác vẫn phải tuân theo quy tắc ví `SAVINGS` không được âm.
- Xoá hoặc hoàn tác một giao dịch góp/rút tiết kiệm thì bản ghi góp/rút tương ứng cũng bị xoá hoặc khôi phục theo.

---

## 9. Quản lý ngân sách

Người dùng đặt ngân sách cho từng danh mục chi tiêu hoặc cho tổng chi tiêu.

### 9.1. Trường dữ liệu

- Tên ngân sách.
- Danh mục chi tiêu (để trống nghĩa là ngân sách tổng cho mọi khoản chi).
- Số tiền ngân sách.
- Kỳ.
- Ngày bắt đầu.
- Ngày kết thúc (bắt buộc với kỳ tuỳ chọn; tuỳ chọn với các kỳ khác).
- Ngày tạo.

### 9.2. Kỳ ngân sách

- Hằng tuần (thứ Hai đến Chủ nhật).
- Hằng tháng.
- Hằng năm.
- Tuỳ chọn (một lần, từ ngày bắt đầu đến ngày kết thúc).

Ngân sách hằng tuần, hằng tháng, hằng năm tự lặp lại mỗi kỳ cho đến khi bị xoá hoặc hết ngày kết thúc. Người dùng có thể xem mức sử dụng của các kỳ trước.

### 9.3. Tính năng

- Tạo, sửa, xoá ngân sách.
- Xem tiến độ sử dụng của kỳ hiện tại và các kỳ trước.
- Theo dõi số tiền còn lại.
- Cảnh báo khi gần đạt và khi vượt ngân sách.

### 9.4. Cách tính

- Đã chi = tổng các giao dịch `EXPENSE` thuộc danh mục (hoặc mọi danh mục nếu là ngân sách tổng), trên mọi ví, trong kỳ.
- Còn lại = Số tiền ngân sách − Đã chi.
- Tỷ lệ sử dụng = Đã chi / Số tiền ngân sách × 100.

### 9.5. Mức cảnh báo

- Dưới 80%: bình thường.
- Từ 80% đến dưới 100%: gần đạt giới hạn.
- Từ 100% trở lên: vượt ngân sách.

Ngưỡng 80% và 100% lưu trong tuỳ chọn người dùng để có thể cho phép điều chỉnh sau này.

### 9.6. Quy tắc

- `TRANSFER` và `ADJUSTMENT` không tính vào ngân sách.
- Mỗi danh mục (và ngân sách tổng) chỉ có một ngân sách đang hoạt động cho mỗi loại kỳ. Ràng buộc này được đảm bảo ở tầng database (unique index một phần, xử lý cả trường hợp danh mục để trống).

---

## 10. Mục tiêu tiết kiệm

### 10.1. Mô hình

- Mỗi mục tiêu tiết kiệm gắn với đúng một ví loại `SAVINGS`. Khi tạo mục tiêu, hệ thống tạo ví tiết kiệm tương ứng (hoặc người dùng chọn một ví tiết kiệm có sẵn chưa gắn mục tiêu).
- Số tiền hiện tại của mục tiêu chính là số dư của ví tiết kiệm đó.
- Tiền trong ví tiết kiệm vẫn là tài sản của người dùng, nên vẫn tính vào tổng số dư.

### 10.2. Trường dữ liệu

- Tên mục tiêu.
- Mô tả.
- Số tiền mục tiêu.
- Số tiền hiện tại (bằng số dư ví tiết kiệm).
- Ví tiết kiệm.
- Ngày bắt đầu.
- Ngày mục tiêu.
- Trạng thái: Đang thực hiện / Hoàn thành / Đã huỷ.
- Ngày tạo.

### 10.3. Ví dụ

- Mua laptop.
- Mua điện thoại.
- Du lịch.
- Quỹ dự phòng.
- Tiết kiệm cá nhân.

### 10.4. Thao tác

- Tạo, sửa, xoá mục tiêu.
- Góp tiền.
- Rút tiền.
- Xem tiến độ và lịch sử góp/rút.
- Đánh dấu hoàn thành, mở lại, huỷ mục tiêu.

### 10.5. Cách tính

- Tiến độ = Số tiền hiện tại / Số tiền mục tiêu × 100.
- Còn thiếu = Số tiền mục tiêu − Số tiền hiện tại.

### 10.6. Quy tắc góp và rút

- Góp tiền là một giao dịch `TRANSFER` từ ví thường sang ví tiết kiệm của mục tiêu. Rút tiền là `TRANSFER` theo chiều ngược lại.
- **Ví `SAVINGS` không được âm.** Mọi thao tác làm số dư ví tiết kiệm xuống dưới 0 đều bị chặn, dù thao tác đó đến từ đâu: rút tiền, chuyển tiền hay chi tiêu từ màn Giao dịch, sửa giảm một lần góp cũ, xoá một lần góp, hoặc hoàn tác xoá.
- Bản ghi góp/rút luôn đi theo giao dịch `TRANSFER` của nó, kể cả khi giao dịch được sửa hoặc xoá từ màn Giao dịch:
  - Sửa số tiền hoặc ngày: bản ghi góp/rút cập nhật theo.
  - Sửa ví hoặc loại khiến giao dịch không còn chạm ví tiết kiệm của mục tiêu: bản ghi góp/rút bị gỡ.
  - Xoá hoặc hoàn tác xoá giao dịch: bản ghi góp/rút bị xoá hoặc khôi phục theo.
- Một `TRANSFER` vào hoặc ra khỏi ví tiết kiệm của mục tiêu, dù tạo ở bất kỳ màn hình nào, đều được ghi nhận là góp hoặc rút.
- Mỗi lần góp hoặc rút có một bản ghi riêng trong `goal_contributions`, liên kết với giao dịch `TRANSFER` tương ứng.
- Phải kiểm tra quyền sở hữu cả hai ví và số tiền hợp lệ.
- Tạo giao dịch, bản ghi góp/rút và cập nhật số dư trong cùng một database transaction.
- Góp và rút không được tính là thu nhập hay chi tiêu, không ảnh hưởng ngân sách, không làm thay đổi tổng số dư.
- Áp dụng chống ghi nhận trùng như §8.8.
- Không tự động cộng tiền vào mục tiêu chỉ vì người dùng tạo một khoản thu nhập.
- Tiền lãi có thể ghi bằng `ADJUSTMENT` trên ví tiết kiệm và tự động cộng vào tiến độ.
- Khi số tiền hiện tại đạt số tiền mục tiêu, mục tiêu tự chuyển sang Hoàn thành và tạo thông báo.
- Mục tiêu đã Hoàn thành thì giữ nguyên trạng thái khi số dư giảm (ví dụ rút tiền ra để mua món đồ đã để dành). Muốn tiếp tục tiết kiệm thì người dùng tự mở lại, hoặc nâng số tiền mục tiêu lên cao hơn số dư.
- Xoá mục tiêu không động đến tiền: ví tiết kiệm vẫn còn, người dùng tự chọn giữ hay lưu trữ.

---

## 11. Giao dịch định kỳ

### 11.1. Tần suất

- `DAILY`: hằng ngày.
- `WEEKLY`: hằng tuần.
- `MONTHLY`: hằng tháng.
- `YEARLY`: hằng năm.

### 11.2. Ví dụ

- Lương nhận ngày 5 hằng tháng.
- Tiền thuê nhà ngày 1 hằng tháng.
- Internet ngày 15 hằng tháng.
- Tự động góp tiết kiệm hằng tháng.

### 11.3. Trường dữ liệu

- Tên.
- Loại giao dịch: `INCOME`, `EXPENSE` hoặc `TRANSFER`.
- Số tiền.
- Ví (với `TRANSFER` là ví nguồn).
- Ví đích (chỉ với `TRANSFER`).
- Danh mục (với `INCOME`/`EXPENSE`).
- Tần suất.
- Chế độ ghi nhận: Tự động (`AUTO`) hoặc Chờ xác nhận (`CONFIRM`).
- Ngày bắt đầu.
- Ngày kết thúc (tuỳ chọn).
- Ngày thực hiện tiếp theo.
- Trạng thái: Đang chạy / Tạm dừng / Đã kết thúc.

### 11.4. Thao tác

- Tạo, sửa, xoá giao dịch định kỳ.
- Tạm dừng, tiếp tục.
- Bỏ qua một kỳ.
- Xác nhận (và sửa số tiền nếu cần) một kỳ đang chờ xác nhận.
- Xem lịch sử thực hiện.

### 11.5. Quy tắc xử lý

- Bộ lập lịch phía backend chạy mỗi giờ, xử lý các kỳ đã đến hạn theo giờ `Asia/Ho_Chi_Minh`.
- Mỗi kỳ chỉ được xử lý một lần: lịch sử thực hiện có ràng buộc duy nhất theo (giao dịch định kỳ, ngày dự kiến). Chạy lại không tạo trùng.
- Chế độ `AUTO`: tạo giao dịch ngay khi đến hạn.
- Chế độ `CONFIRM`: tạo bản ghi chờ xác nhận và gửi thông báo; giao dịch chỉ được tạo khi người dùng xác nhận.
- Kỳ chờ xác nhận tự hết hạn khi kỳ kế tiếp đến hạn, nhưng không quá 7 ngày kể từ ngày dự kiến. Kỳ hết hạn ghi trạng thái `EXPIRED`, không tạo giao dịch và có thông báo cho người dùng.
- Trạng thái của một kỳ: `PENDING_CONFIRMATION`, `COMPLETED`, `SKIPPED` (người dùng bỏ qua), `EXPIRED` (hết hạn xác nhận), `FAILED` (lỗi, kèm lý do).
- Nếu hệ thống ngừng hoạt động và bỏ lỡ kỳ nào, khi chạy lại sẽ xử lý bù từng kỳ bị lỡ.
- Ngày 29, 30, 31 rơi vào tháng không có ngày đó thì thực hiện vào ngày cuối tháng.
- Kỳ bị người dùng bỏ qua ghi trạng thái `SKIPPED` và không tạo giao dịch.
- Khi tạm dừng, không tạo các kỳ tiếp theo. Khi tiếp tục, chỉ tính từ kỳ kế tiếp, không xử lý bù thời gian tạm dừng.
- Sửa giao dịch định kỳ không ảnh hưởng các giao dịch đã tạo trước đó.
- Ví hoặc danh mục bị lưu trữ thì kỳ đó ghi trạng thái `FAILED` kèm lý do và tạo thông báo.

MVP chỉ ghi nhận giao dịch trong hệ thống, không thực hiện thanh toán ngân hàng.

---

## 12. Báo cáo và phân tích

### 12.1. Loại báo cáo

- Báo cáo thu nhập.
- Báo cáo chi tiêu.
- Báo cáo dòng tiền.
- Báo cáo theo danh mục.
- Báo cáo tháng.
- Báo cáo năm.
- Báo cáo theo ví (gồm cả biến động số dư).

### 12.2. Bộ lọc

- Khoảng thời gian.
- Ví.
- Danh mục.
- Loại giao dịch.

### 12.3. Xuất file

- Excel (.xlsx).
- PDF (hiển thị đúng tiếng Việt).

File xuất dùng dữ liệu thực tế và áp dụng đúng bộ lọc đang xem.

### 12.4. Quy tắc tính

- Thu nhập chỉ tính `INCOME`.
- Chi tiêu chỉ tính `EXPENSE`.
- `TRANSFER` và `ADJUSTMENT` không được tính là thu hoặc chi. Báo cáo theo ví vẫn hiển thị chúng như biến động số dư.
- Không tính giao dịch đã xoá.
- Báo cáo, file xuất và Dashboard dùng chung một cách tính.

---

## 13. Thông báo

Hệ thống tạo thông báo trong ứng dụng khi:

- Ngân sách gần đạt giới hạn.
- Ngân sách vượt giới hạn.
- Mục tiêu tiết kiệm hoàn thành.
- Giao dịch định kỳ sắp được ghi nhận (trước 1 ngày) hoặc đang chờ xác nhận.
- Giao dịch định kỳ thực hiện thất bại.
- Sự kiện liên quan đến tài khoản (đổi mật khẩu, đặt lại mật khẩu).

Thông báo gồm: ID, User ID, tiêu đề, nội dung, loại, đã đọc, ngày tạo.

Quy tắc:

- Thông báo chỉ được tạo sau khi nghiệp vụ gây ra nó đã lưu thành công.
- Mỗi ngưỡng ngân sách chỉ thông báo một lần trong mỗi kỳ.
- Người dùng có thể tắt từng loại thông báo trong Cài đặt.

MVP chỉ dùng thông báo trong ứng dụng. Email thông báo và push notification để sau.

---

## 14. Cài đặt và tuỳ chọn

Người dùng tuỳ chỉnh được:

- Giao diện: Sáng / Tối / Theo hệ thống.
- Định dạng ngày.
- Định dạng số.
- Tuỳ chọn thông báo.
- Ví mặc định (chọn sẵn trên form giao dịch).

Chỉ hiển thị, chưa thay đổi được trong MVP:

- Tiền tệ: VND.
- Ngôn ngữ: Tiếng Việt.
- Múi giờ: `Asia/Ho_Chi_Minh`.

---

# PHẦN IV. YÊU CẦU PHI CHỨC NĂNG

## 15. Hiệu năng

- Dashboard phản hồi nhanh với lượng dữ liệu cá nhân thông thường.
- API danh sách giao dịch phải phân trang.
- Có index cho các trường truy vấn thường xuyên.
- Tránh truy vấn database lặp không cần thiết (N+1).
- Dữ liệu biểu đồ được tổng hợp ở backend, không tải toàn bộ giao dịch lên frontend.

## 16. Bảo mật

- Xác thực và phân quyền.
- Hash mật khẩu.
- Kiểm tra dữ liệu đầu vào.
- Chống SQL injection.
- Chống XSS.
- Chống CSRF (cần thiết vì dùng cookie session).
- Cấu hình CORS chặt chẽ.
- Giới hạn tần suất (rate limit) cho đăng nhập, đăng ký, quên mật khẩu.
- Không công khai khoá bí mật; mọi bí mật lấy từ biến môi trường.
- Không cho phép truy cập chéo dữ liệu giữa các tài khoản.

## 17. Độ tin cậy

- Dùng database transaction cho nghiệp vụ nhiều bước.
- Kiểm soát dữ liệu đầu vào.
- Xử lý lỗi nhất quán.
- Ghi log.
- Sao lưu database.
- Kiểm thử các trường hợp biên.
- Có kiểm tra đối soát: số dư mỗi ví bằng tổng bút toán sổ cái.

## 18. Khả năng sử dụng

- Responsive trên máy tính, máy tính bảng và điện thoại.
- Giao diện trực quan.
- Form nhập liệu đơn giản.
- Có trạng thái đang tải.
- Có trạng thái trống.
- Có trạng thái lỗi.
- Có phản hồi khi thao tác thành công.
- Hỗ trợ chế độ sáng và tối.

---

# PHẦN V. KIẾN TRÚC KỸ THUẬT

## 19. Công nghệ

### Frontend

- Next.js (App Router), React, TypeScript.
- Tailwind CSS, shadcn/ui.
- TanStack Query.
- React Hook Form, Zod.
- Recharts.

### Backend

- Java 21, Spring Boot 4, build bằng Gradle.
- Spring Security, Spring Session JDBC.
- Spring Data JPA, Hibernate.
- Bean Validation.

### Database

- PostgreSQL.
- Flyway để quản lý migration.

### Công cụ phát triển

- Git, GitHub.
- Docker, Docker Compose.
- Postman.
- Swagger / OpenAPI.

### Triển khai

- Frontend: Vercel hoặc nền tảng tương đương.
- Backend: VPS hoặc nền tảng hỗ trợ Java.
- Database: PostgreSQL được quản lý hoặc PostgreSQL trên VPS.
- Lưu ảnh đại diện: dịch vụ lưu trữ tương thích S3 (ví dụ Cloudflare R2).
- Email: dịch vụ SMTP (ví dụ Resend, Brevo).

Phiên bản các framework được chọn tương thích tại thời điểm triển khai và cố định trong dự án.

---

## 20. Kiến trúc hệ thống

- Kiến trúc client – server. Frontend giao tiếp với backend qua REST API.
- Frontend gọi `/api` trên chính domain của mình; Next.js chuyển tiếp (rewrite) sang backend. Nhờ vậy cookie session hoạt động mà không cần chia sẻ cookie giữa hai domain.
- Backend chịu trách nhiệm: xác thực, phân quyền, nghiệp vụ, kiểm tra dữ liệu, thao tác database, tính toán tài chính, báo cáo, xuất file, chạy lịch định kỳ.
- Không đặt logic tính toán tài chính quan trọng chỉ ở frontend.

---

## 21. Thiết kế database

Các bảng:

1. `users`
2. `user_preferences`
3. `wallets`
4. `categories`
5. `transactions`
6. `ledger_entries`
7. `budgets`
8. `savings_goals`
9. `goal_contributions`
10. `recurring_transactions`
11. `recurring_execution_logs`
12. `notifications`
13. `password_reset_tokens`
14. `spring_session`, `spring_session_attributes` (do Spring Session quản lý)

### 21.1. Quy tắc chung

- Mọi bảng có khoá chính.
- Có khoá ngoại cho các quan hệ.
- Dữ liệu tiền dùng `NUMERIC(19,2)`; không dùng `FLOAT` hay `DOUBLE`.
- Thời điểm dùng `TIMESTAMPTZ`; ngày giao dịch dùng `DATE`.
- Các bảng nghiệp vụ có `created_at` và `updated_at`.
- Có index cho `user_id`, `transaction_date` và các trường lọc.
- Quản lý thay đổi schema bằng migration.

### 21.2. Toàn vẹn dữ liệu giao dịch

- Mỗi giao dịch liên kết rõ ràng với người dùng và ví liên quan.
- Không cho phép dữ liệu của một người dùng tham chiếu đến ví hoặc danh mục của người dùng khác.
- Tạo, sửa, xoá giao dịch được xử lý sao cho số dư luôn nhất quán với sổ cái.
- Ràng buộc duy nhất: (`user_id`, `client_request_id`) trên giao dịch (góp/rút tiết kiệm cũng là giao dịch nên dùng chung ràng buộc này); (`recurring_transaction_id`, `scheduled_date`) trên lịch sử thực hiện định kỳ.

---

# PHẦN VI. YÊU CẦU GIAO DIỆN

## 22. Điều hướng chính

Thanh bên:

- Tổng quan.
- Giao dịch.
- Ví.
- Ngân sách.
- Mục tiêu tiết kiệm.
- Giao dịch định kỳ.
- Báo cáo.
- Thông báo.
- Cài đặt.

## 23. Các trang chính

### Trang công khai

- Trang giới thiệu.
- Đăng nhập.
- Đăng ký.
- Quên mật khẩu.
- Đặt lại mật khẩu.

### Trang cần đăng nhập

- Tổng quan.
- Danh sách giao dịch.
- Form giao dịch.
- Danh sách ví.
- Chi tiết ví.
- Quản lý danh mục.
- Quản lý ngân sách.
- Mục tiêu tiết kiệm.
- Giao dịch định kỳ.
- Báo cáo.
- Thông báo.
- Hồ sơ.
- Cài đặt.

## 24. Hướng dẫn thiết kế giao diện

Định hướng: dashboard fintech hiện đại, tối giản. Nền sáng, chữ đậm, một màu nhấn duy nhất, nhiều khoảng trắng, đường kẻ mảnh, bóng đổ rất nhẹ.

### Chế độ sáng

- Nền: trắng `#FFFFFF`; nền phụ: `#F9F9FB`.
- Bề mặt (card): trắng.
- Chữ chính: `#18181B`; chữ phụ: `#656B8A`.
- Viền: `#E8EAED`.
- Màu chủ đạo: indigo `#6366F1`.
- Tích cực (thu): xanh lá.
- Tiêu cực (chi): đỏ.
- Cảnh báo: hổ phách.

### Chế độ tối

- Nền: `#111113`.
- Bề mặt: `#18181B`.
- Viền: `#27272A`.
- Chữ: xám nhạt.
- Màu chủ đạo: indigo `#6366F1`.
- Tích cực: xanh lá. Tiêu cực: đỏ. Cảnh báo: hổ phách.

### Nguyên tắc

- Khoảng cách nhất quán.
- Kiểu chữ nhất quán.
- Phân cấp thị giác rõ ràng.
- Component tái sử dụng.
- Form nhất quán.
- Độ tương phản đạt chuẩn tiếp cận.
- Bố cục responsive.
- Tránh hiệu ứng chuyển động không cần thiết.
- Hộp thoại xác nhận cho thao tác nguy hiểm.
- Không chỉ dùng màu để phân biệt thu/chi; luôn có dấu `+`/`−` hoặc biểu tượng.

Chi tiết design system nằm trong `docs/UI_GUIDELINES.md`.

Không dùng dữ liệu tài chính giả làm dữ liệu thật trong tài khoản người dùng. Có thể dùng dữ liệu mẫu trong môi trường phát triển.

---

# PHẦN VII. THIẾT KẾ API

## 25. Các endpoint

API theo chuẩn RESTful. Đường dẫn gốc: `/api/v1`.

Quy ước chung: danh sách dài có phân trang (`page`, `size`, `sort`); lỗi trả về theo định dạng `ProblemDetail` (RFC 9457); số tiền trong JSON là chuỗi (ví dụ `"1250000.00"`).

### Xác thực

- `GET /auth/csrf`
- `POST /auth/register`
- `POST /auth/login`
- `POST /auth/logout`
- `GET /auth/me`
- `POST /auth/forgot-password`
- `POST /auth/reset-password`

### Người dùng

- `PUT /users/me`
- `PUT /users/me/password`
- `POST /users/me/avatar`

### Ví

- `GET /wallets`
- `POST /wallets`
- `GET /wallets/{id}`
- `PUT /wallets/{id}`
- `DELETE /wallets/{id}`
- `POST /wallets/{id}/archive`
- `POST /wallets/{id}/unarchive`
- `POST /wallets/{id}/adjustments`

### Danh mục

- `GET /categories`
- `POST /categories`
- `GET /categories/{id}`
- `PUT /categories/{id}`
- `DELETE /categories/{id}`
- `POST /categories/{id}/archive`
- `POST /categories/{id}/unarchive`

### Giao dịch

- `GET /transactions`
- `POST /transactions`
- `GET /transactions/{id}`
- `PUT /transactions/{id}`
- `DELETE /transactions/{id}`
- `POST /transactions/{id}/restore`

### Ngân sách

- `GET /budgets`
- `POST /budgets`
- `GET /budgets/{id}`
- `PUT /budgets/{id}`
- `DELETE /budgets/{id}`

### Mục tiêu tiết kiệm

- `GET /savings-goals`
- `POST /savings-goals`
- `GET /savings-goals/{id}`
- `PUT /savings-goals/{id}`
- `DELETE /savings-goals/{id}`
- `POST /savings-goals/{id}/complete`

### Góp và rút tiết kiệm

- `GET /savings-goals/{id}/contributions`
- `POST /savings-goals/{id}/contributions`
- `POST /savings-goals/{id}/withdrawals`

### Giao dịch định kỳ

- `GET /recurring-transactions`
- `POST /recurring-transactions`
- `GET /recurring-transactions/{id}`
- `PUT /recurring-transactions/{id}`
- `DELETE /recurring-transactions/{id}`
- `POST /recurring-transactions/{id}/pause`
- `POST /recurring-transactions/{id}/resume`
- `POST /recurring-transactions/{id}/skip-next`
- `GET /recurring-transactions/{id}/executions`
- `POST /recurring-transactions/{id}/executions/{executionId}/skip`
- `POST /recurring-transactions/{id}/executions/{executionId}/confirm`

### Báo cáo

- `GET /reports/overview`
- `GET /reports/income-expense`
- `GET /reports/category`
- `GET /reports/cash-flow`
- `GET /reports/wallet`
- `GET /reports/export`

### Thông báo

- `GET /notifications`
- `GET /notifications/unread-count`
- `PATCH /notifications/{id}/read`
- `PATCH /notifications/read-all`

### Cài đặt

- `GET /settings`
- `PUT /settings`

Đây là thiết kế định hướng. Request, response, validation, phân trang và phân quyền chi tiết được hoàn thiện trong `docs/API_SPECIFICATION.md` trước khi triển khai.

---

# PHẦN VIII. LỘ TRÌNH PHÁT TRIỂN

## 26. Lộ trình theo giai đoạn

Dự án không có hạn chót. Các giai đoạn đi theo thứ tự phụ thuộc; mỗi giai đoạn kết thúc bằng một bản chạy được. Ưu tiên làm đúng và chắc phần lõi (xác thực, ví, giao dịch, sổ cái) trước khi mở rộng.

### Giai đoạn 1 – Lên kế hoạch và nền tảng

- Hoàn thiện PRD.
- Phân tích use case.
- Thiết kế ERD.
- Thiết kế UI/UX.
- Khởi tạo GitHub repository.
- Khởi tạo frontend và backend.
- Kết nối PostgreSQL, thiết lập Flyway.
- Dựng thử cơ chế Next.js chuyển tiếp `/api` sang backend, kèm cookie session và CSRF, trên môi trường giống production (frontend trên Vercel, backend chạy profile `prod` sau HTTPS) với một endpoint mẫu. Phải chạy được trước khi sang giai đoạn 2. Đã đạt ngày 22/12/2026; phần VPS chuyển sang giai đoạn 8 (A41).

Kết quả: cấu trúc dự án, ERD, wireframe ban đầu, môi trường phát triển.

### Giai đoạn 2 – Xác thực và thiết lập lõi

- Đăng ký, đăng nhập, đăng xuất, quên mật khẩu.
- Hồ sơ người dùng.
- Xác thực, phân quyền, bảo vệ route.
- Danh mục mặc định.
- Tuỳ chọn người dùng.

Kết quả: xác thực hoàn chỉnh, cô lập dữ liệu người dùng hoạt động.

### Giai đoạn 3 – Ví và giao dịch

- CRUD ví, lưu trữ ví, điều chỉnh số dư.
- Quản lý danh mục.
- Giao dịch thu, chi, chuyển tiền.
- Sổ cái và số dư.
- Lịch sử, lọc, kiểm tra dữ liệu giao dịch.
- Xoá mềm và hoàn tác.

Kết quả: hệ thống giao dịch tài chính cốt lõi.

### Giai đoạn 4 – Dashboard

- Tính số dư, thu nhập, chi tiêu, dòng tiền.
- Thống kê giao dịch.
- Biểu đồ.
- Giao dịch gần đây.
- Bộ lọc thời gian.

Kết quả: Dashboard dùng dữ liệu thật từ database.

### Giai đoạn 5 – Ngân sách và mục tiêu tiết kiệm

- CRUD ngân sách, tiến độ, cảnh báo.
- CRUD mục tiêu tiết kiệm, ví tiết kiệm.
- Góp, rút, tiến độ, hoàn thành mục tiêu.

Kết quả: quản lý ngân sách và tiết kiệm.

### Giai đoạn 6 – Giao dịch định kỳ và báo cáo

- CRUD giao dịch định kỳ.
- Lập lịch, lịch sử thực hiện, chống trùng.
- Chế độ tự động và chờ xác nhận, tự hết hạn kỳ chờ.
- Bộ test integration cho định kỳ với PostgreSQL thật và đồng hồ giả lập (`Clock`): chạy lại nhiều lần, chạy song song, xử lý bù sau nhiều ngày ngừng hoạt động, ngày 29–31, năm nhuận, tạm dừng/tiếp tục, hết hạn xác nhận.
- Báo cáo thu nhập, chi tiêu, dòng tiền, danh mục, ví.
- Xuất Excel và PDF.
- Thông báo.

Kết quả: hệ thống định kỳ, báo cáo và thông báo.

### Giai đoạn 7 – Kiểm thử và tối ưu

- Unit test, integration test, API test.
- Kiểm thử bảo mật.
- Kiểm thử responsive.
- Tối ưu hiệu năng.
- Xử lý lỗi, sửa bug.

Kết quả: bản ứng viên phát hành.

### Giai đoạn 8 – Triển khai và thử nghiệm với người dùng

- Môi trường production, biến môi trường.
- Sao lưu database.
- Triển khai frontend và backend, HTTPS.
- Kiểm thử trên production.
- Thu thập phản hồi người dùng.
- Hoàn thiện tài liệu.

Kết quả: Finora MVP chạy trực tuyến.

---

# PHẦN IX. KIỂM THỬ VÀ TIÊU CHÍ NGHIỆM THU

## 27. Tiêu chí nghiệm thu cốt lõi

### Xác thực

- Người dùng đăng ký thành công.
- Không cho phép email trùng.
- Người dùng đăng nhập được với thông tin đúng.
- API được bảo vệ.
- Không thể xem dữ liệu của người khác.
- Đặt lại mật khẩu qua email hoạt động; liên kết hết hạn hoặc đã dùng thì bị từ chối.

### Giao dịch

- Tạo thu nhập làm tăng số dư ví.
- Tạo chi tiêu làm giảm số dư ví.
- Chuyển tiền làm giảm số dư ví nguồn và tăng số dư ví đích.
- Chuyển tiền không làm thay đổi tổng tài sản.
- Sửa giao dịch (kể cả đổi loại hoặc đổi ví) cập nhật chính xác số dư.
- Xoá giao dịch hoàn nguyên chính xác số dư; hoàn tác xoá áp dụng lại chính xác.
- Gửi lặp request tạo giao dịch không tạo bản ghi trùng.
- Số dư mỗi ví luôn bằng tổng bút toán sổ cái, kể cả khi có nhiều thao tác đồng thời.

### Ngân sách

- Tính chính xác số tiền đã chi.
- Không tính chuyển tiền và điều chỉnh số dư.
- Cảnh báo đúng ngưỡng, mỗi ngưỡng một lần mỗi kỳ.

### Mục tiêu tiết kiệm

- Góp tiền làm tăng tiến độ mục tiêu và số dư ví tiết kiệm.
- Rút tiền sau khi mục tiêu hoàn thành không làm mục tiêu quay lại Đang thực hiện.
- Góp tiền được ghi nhận đúng trong lịch sử tài chính dưới dạng chuyển tiền.
- Góp tiền không làm thay đổi tổng tài sản, không tính vào chi tiêu.
- Không ghi nhận hai lần khi API bị gửi lặp.
- Không thể làm ví tiết kiệm âm bằng bất kỳ đường nào (rút, chuyển, chi, sửa, xoá, hoàn tác).
- Sửa hoặc xoá giao dịch góp từ màn Giao dịch thì tiến độ và lịch sử góp của mục tiêu cập nhật đúng.

### Giao dịch định kỳ

- Chạy lại bộ lập lịch (kể cả chạy song song) không tạo giao dịch trùng.
- Kỳ bị lỡ được xử lý bù đúng một lần.
- Tạm dừng thì không tạo kỳ mới.
- Kỳ chờ xác nhận hết hạn đúng thời điểm và không tạo giao dịch.
- Ngày 29–31 và năm nhuận được xử lý đúng.

### Báo cáo

- Tổng thu nhập khớp với các giao dịch `INCOME`.
- Tổng chi tiêu khớp với các giao dịch `EXPENSE`.
- Chuyển tiền và điều chỉnh số dư không xuất hiện trong tổng thu hoặc tổng chi.
- Bộ lọc thời gian hoạt động chính xác theo giờ Việt Nam.
- File PDF hiển thị đúng tiếng Việt.

### Giao diện

- Chế độ sáng hoạt động.
- Chế độ tối hoạt động.
- Giao diện responsive.
- Không có lỗi nghiêm trọng trong các luồng sử dụng chính.

---

# PHẦN X. PHÁT TRIỂN TƯƠNG LAI

## 28. Giai đoạn 2 – Trợ lý tài chính AI

Sau khi MVP hoàn thiện và dữ liệu ổn định, có thể phát triển:

- Trợ lý tài chính AI.
- Tìm kiếm giao dịch bằng ngôn ngữ tự nhiên.
- Phân tích thói quen chi tiêu.
- Gợi ý ngân sách.
- Phát hiện chi tiêu bất thường.
- Tóm tắt tài chính hằng tháng.
- Báo cáo tài chính dạng hội thoại.

AI chỉ được phân tích dữ liệu người dùng đã cho phép truy cập.

AI không được tự ý tạo, sửa hoặc xoá giao dịch nếu chưa có xác nhận rõ ràng của người dùng.

## 29. Giai đoạn 3 – Mở rộng sản phẩm

- PWA.
- Ứng dụng mobile.
- Kết nối ngân hàng.
- Đa tiền tệ.
- Tài chính chung cho gia đình.
- Phân tích tài chính nâng cao.
- Gói thuê bao.
- Gộp ví.
- Chuyển ngân sách dư sang kỳ sau.
- Email thông báo và push notification.

---

# PHẦN XI. ĐỊNH NGHĨA HOÀN THÀNH

Một chức năng chỉ được coi là hoàn thành khi:

1. Frontend đã hoàn thiện.
2. Backend API hoạt động.
3. Database được cập nhật bằng migration.
4. Kiểm tra dữ liệu đầy đủ.
5. Phân quyền đã được kiểm tra.
6. Nghiệp vụ đúng.
7. Có xử lý lỗi.
8. Có test cho nghiệp vụ quan trọng.
9. Đã kiểm tra giao diện.
10. Đã cập nhật tài liệu.

Không đánh dấu một chức năng là hoàn thành chỉ vì giao diện đã xuất hiện.

---

# MỤC TIÊU SẢN PHẨM CUỐI CÙNG

Finora MVP được coi là hoàn thành khi người dùng có thể:

1. Đăng ký và đăng nhập.
2. Tạo nhiều ví tài chính.
3. Quản lý danh mục.
4. Ghi nhận thu nhập và chi tiêu.
5. Chuyển tiền giữa các ví.
6. Theo dõi tổng số dư.
7. Thiết lập ngân sách.
8. Theo dõi mục tiêu tiết kiệm.
9. Quản lý giao dịch định kỳ.
10. Xem báo cáo tài chính.
11. Xuất dữ liệu.
12. Sử dụng hệ thống trên máy tính và điện thoại.
13. Chuyển đổi chế độ sáng và tối.

**Finora phải là một sản phẩm tài chính có nghiệp vụ chính xác, dữ liệu nhất quán, bảo mật và có khả năng mở rộng.**

---

# PHỤ LỤC A. QUYẾT ĐỊNH THIẾT KẾ

Các quyết định đã được product owner chốt; tài liệu thiết kế khác phải tuân theo.

| # | Chủ đề | Quyết định | Lý do |
|---|---|---|---|
| A1 | Kiến trúc | Next.js (chỉ frontend) + Spring Boot (backend), monorepo `frontend/` `backend/` `docs/` | `BigDecimal` cho tiền, transaction DB mạnh, bộ lập lịch chạy nền ổn định |
| A2 | Tiền tệ | Chỉ VND. `BigDecimal` + `NUMERIC(19,2)`; tiền trong JSON là chuỗi; có cột `currency` mặc định `'VND'` | Giữ phạm vi MVP gọn, vẫn mở rộng được |
| A3 | Số dư | Sổ cái `ledger_entries` + số dư lưu sẵn trên ví, cập nhật trong cùng transaction, khoá ví theo thứ tự ID | Một cách xử lý chung cho mọi loại giao dịch, đối soát được |
| A4 | Số dư ban đầu | Ghi bằng giao dịch `ADJUSTMENT` "Số dư đầu kỳ" | Mọi thay đổi số dư đều có lịch sử |
| A5 | Điều chỉnh số dư | Loại giao dịch `ADJUSTMENT` riêng, không tính vào thu/chi/ngân sách | Không làm sai báo cáo thu chi |
| A6 | Sửa giao dịch | Được đổi loại, ví, số tiền | Sổ cái làm việc này an toàn |
| A7 | Xoá giao dịch | Xoá mềm + hoàn tác 10 giây; xoá vĩnh viễn sau 30 ngày | Tránh mất dữ liệu do lỡ tay |
| A8 | Xoá ví | Chặn nếu ví đã có giao dịch; gợi ý lưu trữ | Không làm hỏng số dư ví đối ứng |
| A9 | Tên giao dịch | Tách `title` và `note` | Danh sách gọn, tìm kiếm tốt |
| A10 | Ngày giao dịch | `DATE`; khoảng thời gian tính theo `Asia/Ho_Chi_Minh`, tuần bắt đầu thứ Hai | Tránh lỗi múi giờ |
| A11 | Danh mục mặc định | Sao chép cho từng người dùng khi đăng ký | Người dùng tuỳ biến được, truy vấn đơn giản |
| A12 | Ngân sách | Quy tắc lặp theo kỳ, tính trực tiếp; cho phép ngân sách tổng (không danh mục) | Xem được kỳ trước, đáp ứng nhu cầu phổ biến |
| A13 | Tiết kiệm | Mỗi mục tiêu gắn đúng một ví `SAVINGS`; góp/rút là `TRANSFER`; tiến độ = số dư ví | Không bao giờ tính trùng, tổng tài sản đúng |
| A14 | Giao dịch định kỳ | Chế độ `AUTO`/`CONFIRM` theo từng quy tắc; xử lý bù kỳ lỡ; unique (quy tắc, ngày dự kiến) | Phù hợp cả khoản cố định và khoản thay đổi |
| A15 | Chống gửi lặp | `client_request_id` (UUID) với unique (`user_id`, `client_request_id`) | Đơn giản, chống trùng ngay khi ghi |
| A16 | Xác thực | Session phía server (Spring Session JDBC), cookie HttpOnly `SameSite=Lax`, CSRF token, rate limit; frontend gọi backend qua rewrite cùng domain | Thu hồi phiên ngay, ít bề mặt tấn công |
| A17 | Quên mật khẩu | Email qua SMTP; token một lần, hạn 30 phút, lưu hash | Cần thiết cho người dùng thật |
| A18 | Thông báo | Sự kiện sau commit; mỗi ngưỡng ngân sách một lần mỗi kỳ; frontend hỏi số chưa đọc định kỳ | Tách khỏi nghiệp vụ chính |
| A19 | Ảnh đại diện | Lưu trên dịch vụ tương thích S3 (Cloudflare R2); mặc định là chữ cái đầu tên | Không phụ thuộc đĩa máy chủ |
| A20 | Xuất file | Excel bằng Apache POI; PDF bằng mẫu HTML (Thymeleaf) + openhtmltopdf, nhúng font tiếng Việt | Dàn trang dễ, hiển thị đúng dấu |
| A21 | Giao diện | Màu chủ đạo indigo `#6366F1`; tối giản theo ảnh tham khảo | Nhất quán với design system |
| A22 | Thời hạn | Không có hạn chót; phát triển theo giai đoạn | Dự án cá nhân |
| A23 | Ví tiết kiệm âm | Chặn mọi thao tác làm ví `SAVINGS` âm, từ bất kỳ đường nào | Tiến độ mục tiêu không bao giờ âm; quy tắc không bị lách |
| A24 | Góp tiền sửa từ màn Giao dịch | Bản ghi góp/rút luôn đi theo giao dịch `TRANSFER` của nó (sửa, xoá, hoàn tác) | Lịch sử góp luôn khớp số dư ví |
| A25 | Kỳ chờ xác nhận | Hết hạn khi kỳ kế tiếp đến hạn, tối đa 7 ngày; trạng thái `EXPIRED` | Không dồn bản nháp với khoản hằng ngày |
| A26 | Hoàn tác khi ví/danh mục đã lưu trữ | Vẫn cho hoàn tác; xoá ví thì xoá vĩnh viễn giao dịch đã xoá mềm của ví | Hoàn tác không phải tạo mới; tránh tham chiếu tới ví không còn |
| A27 | Ngân sách tổng | Một ngân sách tổng cho mỗi loại kỳ, đảm bảo bằng unique index một phần | Ràng buộc ở database chắc hơn ở code |
| A28 | Rủi ro deploy | Dựng thử proxy `/api` + cookie + CSRF trên Vercel + VPS ngay giai đoạn 1 | Phát hiện sớm lỗi khó sửa về sau |
| A29 | Rủi ro định kỳ | Bộ test integration với PostgreSQL thật và `Clock` giả lập (chạy lại, song song, xử lý bù, ngày cuối tháng, hết hạn) | Định kỳ là chỗ dễ tạo trùng nhất |
| A30 | Mục tiêu đã hoàn thành | Giữ `COMPLETED` khi số dư giảm; chỉ quay lại `IN_PROGRESS` khi người dùng mở lại hoặc nâng số tiền mục tiêu lên cao hơn số dư | Rút tiền để dùng đúng mục đích là kết quả mong muốn |
| A31 | Ngày hợp lệ | Ngày giao dịch không ở tương lai; ngày bắt đầu quy tắc định kỳ không ở quá khứ | Số dư luôn là số dư hôm nay; khoản tương lai dùng giao dịch định kỳ |
| A32 | Phiên đăng nhập | Hết hạn sau 7 ngày không hoạt động, vẫn giữ khi đóng trình duyệt, không có ô chọn "ghi nhớ đăng nhập"; đăng ký xong tự đăng nhập, đặt lại mật khẩu xong thì không | Cân bằng tiện dụng và an toàn |
| A33 | Ví mặc định | Có tuỳ chọn ví chọn sẵn trên form giao dịch | Nhập liệu nhanh |
| A34 | Chống gửi lặp khi góp/rút | `client_request_id` chỉ nằm trên `transactions`, không lặp lại ở `goal_contributions` | Góp/rút luôn là một giao dịch |
| A35 | Xoá ví và danh mục đang được dùng | Chặn xoá ví còn quy tắc định kỳ hoặc mục tiêu; chặn xoá danh mục còn ngân sách hoặc quy tắc định kỳ | Tránh quy tắc trỏ tới đối tượng không còn |
| A36 | Giới hạn API | Ví, danh mục, ngân sách, mục tiêu, quy tắc định kỳ trả đủ, không phân trang; báo cáo tối đa 5 năm; xuất tối đa 10.000 giao dịch; rate limit theo `API_SPECIFICATION.md` §1.8 | Đủ cho dữ liệu cá nhân |
| A37 | IP cho rate limit | Next.js gửi IP client kèm khoá bí mật dùng chung; backend chỉ tin IP đó khi khoá đúng | Vercel thường không có dải IP cố định để tin cậy |
| A38 | Giao diện | Bộ màu đạt tương phản AA, "Danh mục" là liên kết phụ, thanh điều hướng dưới trên điện thoại, xoá giao dịch không cần dialog (`UI_GUIDELINES.md` §12) | Nhất quán, dễ tiếp cận |
| A39 | Chi tiết kỹ thuật | Các lựa chọn ở mục "Điểm đã duyệt" của `ARCHITECTURE.md`, `DATABASE.md`, `API_SPECIFICATION.md` | Đã duyệt ngày 22/12/2026 |
| A40 | Phiên bản backend | Spring Boot 4 (bắt đầu từ 4.2.1) thay cho Spring Boot 3 | Nhánh 3.x không còn trên trang tạo dự án chính thức; đổi khi chưa có code thì ít tốn công nhất. Duyệt ngày 22/12/2026 |
| A41 | Dựng thử deploy | Giai đoạn 1 thử Vercel với backend qua đường hầm HTTPS tạm; dựng VPS và tên miền ở giai đoạn 8, trước khi có người dùng thật | Phần dễ sai nhất (Vercel chuyển tiếp cookie, CSRF, IP) đã kiểm chứng mà chưa tốn chi phí |
