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
  actions?: string[];
  blocks: Block[];
};

const repeat = (count: number, block: Block): Block[] => Array.from({ length: count }, () => block);

const FILTER_BAR: Block = { label: "Bộ lọc", note: "Khoảng thời gian · Ví · Danh mục · Loại; lưu trên URL", height: "sm" };

export const SCREENS: Record<string, Screen> = {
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
};

/** `["reports"]` → bản phác `reports`. */
export function findScreen(segments: string[]): Screen | undefined {
  const key = segments.join("/");
  return Object.hasOwn(SCREENS, key) ? SCREENS[key] : undefined;
}
