import { useSettings } from "./queries";

/** Định dạng ngày và tiền người dùng đã chọn; chưa tải xong cài đặt thì dùng mặc định. */
export function useFormats() {
  const { data } = useSettings();
  return { numberFormat: data?.numberFormat ?? "DOT_GROUPING", dateFormat: data?.dateFormat ?? "DD_MM_YYYY" } as const;
}
