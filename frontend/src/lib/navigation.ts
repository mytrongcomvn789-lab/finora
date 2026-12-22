export const HOME_PATH = "/dashboard";

/** Trang cần mở sau khi đăng nhập. Chỉ nhận địa chỉ trong chính trang web, để liên kết giả không đưa người dùng đi nơi khác. */
export function afterLoginUrl(next: string | null, origin = window.location.origin): string {
  const home = new URL(HOME_PATH, origin).href;
  if (!next?.startsWith("/")) return home;
  try {
    const url = new URL(next, origin);
    // Trả URL đầy đủ: phần đường dẫn có thể bắt đầu bằng "//", dùng riêng thì trình duyệt hiểu là domain khác
    return url.origin === origin ? url.href : home;
  } catch {
    return home;
  }
}

/** Tải lại cả trang (không dùng router) để không còn dữ liệu của phiên trước trong bộ nhớ. */
export function openPage(url: string) {
  window.location.assign(url);
}
