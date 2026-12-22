/**
 * Bản phác các màn hình trong UI_GUIDELINES.md §10. Tạm thời: làm xong trang thật nào thì xoá mục tương ứng ở đây
 * (trang thật tự được ưu tiên hơn route `[...screen]`). Không đặt số liệu giả vào bản phác.
 */
export type Block = {
  label: string;
  note?: string;
  width?: "full" | "twoThirds" | "half" | "third" | "quarter";
  height?: "sm" | "md" | "lg";
};

export type Screen = {
  title: string;
  /** Trang con: tên trang khác tên trên topbar. */
  child?: boolean;
  actions?: string[];
  links?: { label: string; href: string }[];
  blocks: Block[];
};

const repeat = (count: number, block: Block): Block[] => Array.from({ length: count }, () => block);

const FILTER_BAR: Block = { label: "Bộ lọc", note: "Khoảng thời gian · Ví · Danh mục · Loại; lưu trên URL", height: "sm" };

const TRANSACTION_FORM: Block[] = [
  { label: "Loại: Chi / Thu / Chuyển tiền", width: "twoThirds", height: "sm" },
  { label: "Ảnh hưởng tới số dư", note: "Xem trước số dư ví sau khi lưu", width: "third", height: "sm" },
  { label: "Số tiền", note: "Ô lớn ở đầu form, bàn phím số", width: "twoThirds", height: "sm" },
  { label: "Ví", note: "Chuyển tiền: thêm ví đích", width: "twoThirds", height: "sm" },
  { label: "Danh mục", note: "Lưới icon, lọc theo loại", width: "twoThirds" },
  { label: "Ngày · Tên · Ghi chú", width: "twoThirds" },
  { label: "Lưu / Huỷ", width: "twoThirds", height: "sm" },
];

export const SCREENS: Record<string, Screen> = {
  dashboard: {
    title: "Tổng quan",
    blocks: [
      { label: "Khoảng thời gian", note: "Hôm nay · Tuần này · Tháng này · Tháng trước · Tuỳ chọn", height: "sm" },
      { label: "Tổng số dư", width: "quarter" },
      { label: "Tổng thu nhập", width: "quarter" },
      { label: "Tổng chi tiêu", width: "quarter" },
      { label: "Dòng tiền ròng", width: "quarter" },
      { label: "Cảnh báo ví âm", note: "Chỉ hiện khi có ví âm", height: "sm" },
      { label: "Thu và chi theo thời gian", width: "twoThirds", height: "lg" },
      { label: "Chi theo danh mục", width: "third", height: "lg" },
      { label: "Xu hướng chi 6 tháng", width: "half", height: "lg" },
      { label: "Tiến độ ngân sách", width: "half", height: "lg" },
      { label: "Giao dịch gần đây", note: "5 dòng, liên kết Xem tất cả" },
    ],
  },
  transactions: {
    title: "Giao dịch",
    links: [{ label: "Sửa giao dịch", href: "/transactions/1/edit" }],
    blocks: [
      { label: "Bộ lọc", note: "Khoảng ngày · Loại · Ví · Danh mục · Bộ lọc khác · Tìm kiếm; lưu trên URL", height: "sm" },
      { label: "Danh sách giao dịch", note: "Bảng; trên điện thoại là danh sách thẻ. Mỗi dòng có menu Sửa, Xoá (hoàn tác trong 10 giây)", height: "lg" },
      { label: "Phân trang", height: "sm" },
    ],
  },
  "transactions/new": { title: "Thêm giao dịch", child: true, blocks: TRANSACTION_FORM },
  "transactions/[id]/edit": { title: "Sửa giao dịch", child: true, blocks: TRANSACTION_FORM },
  wallets: {
    title: "Ví",
    actions: ["Thêm ví"],
    links: [{ label: "Chi tiết ví", href: "/wallets/1" }],
    blocks: [
      { label: "Tổng số dư" },
      { label: "Đang hoạt động / Đã lưu trữ", height: "sm" },
      ...repeat(3, { label: "Thẻ ví", note: "Icon loại · Tên · Số dư · Nhãn", width: "third" }),
    ],
  },
  "wallets/[id]": {
    title: "Chi tiết ví",
    child: true,
    actions: ["Sửa", "Điều chỉnh số dư", "Lưu trữ", "Xoá"],
    blocks: [
      { label: "Tên · Loại · Số dư lớn", note: "Ví tiết kiệm có liên kết tới mục tiêu" },
      { label: "Biến động số dư 30 ngày", height: "lg" },
      { label: "Giao dịch của ví", height: "lg" },
    ],
  },
  categories: {
    title: "Danh mục",
    actions: ["Thêm danh mục"],
    blocks: [
      { label: "Chi tiêu / Thu nhập", height: "sm" },
      ...repeat(6, { label: "Danh mục", note: "Icon màu · Tên · Nhãn · Menu", width: "third", height: "sm" }),
      { label: "Đã lưu trữ", note: "Thu gọn", height: "sm" },
    ],
  },
  budgets: {
    title: "Ngân sách",
    actions: ["Thêm ngân sách"],
    links: [{ label: "Chi tiết ngân sách", href: "/budgets/1" }],
    blocks: repeat(3, { label: "Thẻ ngân sách", note: "Tên · Danh mục · Kỳ · Đã chi / Ngân sách · Thanh tiến độ · Còn lại", width: "third", height: "lg" }),
  },
  "budgets/[id]": {
    title: "Chi tiết ngân sách",
    child: true,
    actions: ["Sửa", "Xoá"],
    blocks: [
      { label: "Tiến độ kỳ đang xem", note: "Đã chi · Còn lại · Phần trăm" },
      { label: "Các kỳ trước", note: "Biểu đồ cột", height: "lg" },
      { label: "Giao dịch chi trong kỳ", height: "lg" },
    ],
  },
  goals: {
    title: "Mục tiêu tiết kiệm",
    actions: ["Thêm mục tiêu"],
    links: [{ label: "Chi tiết mục tiêu", href: "/goals/1" }],
    blocks: repeat(3, { label: "Thẻ mục tiêu", note: "Tên · Tiến độ · Hiện có / Mục tiêu · Ngày · Trạng thái", width: "third", height: "lg" }),
  },
  "goals/[id]": {
    title: "Chi tiết mục tiêu",
    child: true,
    actions: ["Góp tiền", "Rút tiền", "Menu"],
    blocks: [
      { label: "Tiến độ lớn", width: "twoThirds", height: "lg" },
      { label: "Ví tiết kiệm", width: "third", height: "lg" },
      { label: "Lịch sử góp và rút", note: "Có phân trang", height: "lg" },
    ],
  },
  recurring: {
    title: "Giao dịch định kỳ",
    actions: ["Thêm quy tắc"],
    links: [{ label: "Chi tiết quy tắc", href: "/recurring/1" }],
    blocks: [
      { label: "Chờ xác nhận", note: "Tên · Ngày · Số tiền sửa được · Xác nhận / Bỏ qua · Hạn chót; chỉ hiện khi có" },
      { label: "Danh sách quy tắc", note: "Tên · Loại · Số tiền · Tần suất · Chế độ · Lần tiếp theo · Trạng thái · Menu", height: "lg" },
    ],
  },
  "recurring/[id]": {
    title: "Chi tiết quy tắc định kỳ",
    child: true,
    actions: ["Tạm dừng", "Bỏ qua kỳ tới", "Sửa", "Xoá"],
    blocks: [
      { label: "Thông tin quy tắc" },
      { label: "Lịch sử thực hiện", note: "Ngày · Trạng thái · Giao dịch · Lý do lỗi", height: "lg" },
    ],
  },
  reports: {
    title: "Báo cáo",
    actions: ["Xuất Excel / PDF"],
    blocks: [
      { label: "Thu chi / Danh mục / Dòng tiền / Theo ví", height: "sm" },
      FILTER_BAR,
      ...repeat(3, { label: "Số liệu tóm tắt", width: "third" }),
      { label: "Biểu đồ", height: "lg" },
      { label: "Bảng chi tiết", height: "lg" },
    ],
  },
  notifications: {
    title: "Thông báo",
    actions: ["Đánh dấu tất cả đã đọc"],
    blocks: [
      { label: "Tất cả / Chưa đọc", height: "sm" },
      ...repeat(4, { label: "Thông báo", note: "Icon · Tiêu đề · Nội dung · Thời gian · Chấm chưa đọc", height: "sm" }),
    ],
  },
  profile: {
    title: "Hồ sơ",
    blocks: [
      { label: "Ảnh đại diện", note: "Ảnh hoặc chữ cái đầu tên, nút đổi ảnh", width: "third", height: "lg" },
      { label: "Thông tin", note: "Họ tên · Email (chỉ đọc)", width: "twoThirds", height: "lg" },
      { label: "Đổi mật khẩu", note: "Mật khẩu hiện tại · Mật khẩu mới · Xác nhận" },
    ],
  },
  settings: {
    title: "Cài đặt",
    links: [{ label: "Quản lý danh mục", href: "/categories" }],
    blocks: [
      { label: "Định dạng", note: "Ngày · Số · Xem trước" },
      { label: "Giao dịch", note: "Ví mặc định", height: "sm" },
      { label: "Thông báo", note: "Ngân sách · Mục tiêu · Định kỳ · Tài khoản (luôn bật)" },
      { label: "Thông tin chỉ đọc", note: "Tiền tệ · Ngôn ngữ · Múi giờ · Ngưỡng ngân sách" },
    ],
  },
};

/** `["wallets", "7"]` → bản phác `wallets/[id]`. */
export function findScreen(segments: string[]): Screen | undefined {
  const exact = segments.join("/");
  const withId = segments.map((segment, index) => (index === 1 ? "[id]" : segment)).join("/");
  return [exact, withId].filter((key) => Object.hasOwn(SCREENS, key)).map((key) => SCREENS[key])[0];
}
