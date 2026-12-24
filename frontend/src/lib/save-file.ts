/** Lưu file đã tải vào máy, như khi bấm một liên kết tải xuống. */
export function saveFile({ name, blob }: { name: string; blob: Blob }) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  // Trình duyệt cần một chút thời gian để bắt đầu đọc file
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}
