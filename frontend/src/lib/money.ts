/**
 * Định dạng tiền. Tiền luôn là chuỗi từ API ("1250000.00"); tính bằng BigInt vì `NUMERIC(19,2)`
 * vượt quá khoảng số nguyên chính xác của `number`.
 */
export type NumberFormat = "DOT_GROUPING" | "COMMA_GROUPING";

const SEPARATORS = {
  DOT_GROUPING: { group: ".", decimal: "," },
  COMMA_GROUPING: { group: ",", decimal: "." },
} as const;

const MINUS = "\u2212";
const NBSP = "\u00a0";
const MILLION = 1_000_000n;
const BILLION = 1_000_000_000n;

export type FormatMoneyOptions = {
  format?: NumberFormat;
  /** `auto`: chỉ hiện dấu trừ; `always`: thêm dấu cộng cho số dương; `never`: bỏ dấu. */
  sign?: "auto" | "always" | "never";
};

/** `"1250000.00"` → `1.250.000 ₫` */
export function formatMoney(value: string, { format = "DOT_GROUPING", sign = "auto" }: FormatMoneyOptions = {}): string {
  const { negative, units, fraction } = parse(value);
  const { group, decimal } = SEPARATORS[format];
  // VND không có phần lẻ; nếu vẫn có (ví dụ số trung bình) thì hiện ra chứ không giấu
  const decimals = fraction === "00" ? "" : decimal + fraction;
  return signOf(negative, units > 0n || fraction !== "00", sign) + groupDigits(units, group) + decimals + `${NBSP}₫`;
}

/** Dạng rút gọn cho dashboard: `1,2 tr`, `3,5 tỷ`. Dưới một triệu thì hiện đầy đủ. */
export function formatMoneyCompact(value: string, options: FormatMoneyOptions = {}): string {
  const { format = "DOT_GROUPING", sign = "auto" } = options;
  const { negative, units } = parse(value);
  if (units < MILLION) return formatMoney(value, options);

  let tenths = roundToTenths(units, MILLION);
  let suffix = "tr";
  // 999.950.000 làm tròn thành 1.000 tr, nên chuyển sang 1 tỷ
  if (tenths >= 10_000n) {
    tenths = roundToTenths(units, BILLION);
    suffix = "tỷ";
  }
  const { group, decimal } = SEPARATORS[format];
  const rest = tenths % 10n;
  return signOf(negative, true, sign) + groupDigits(tenths / 10n, group) + (rest ? decimal + rest : "") + NBSP + suffix;
}

/**
 * Đọc số tiền người dùng gõ hoặc dán, trả chuỗi số nguyên để gửi API, hoặc `null` nếu không chắc chắn hiểu đúng.
 * Nhận `1250000`, `1.250.000`, `1,250,000 ₫`, `1250000.00`; từ chối `12.5`, `1.25.000`.
 */
export function parseMoneyInput(text: string): string | null {
  const cleaned = text.replace(/[\s₫đ]/gi, "").replace(MINUS, "-");
  const match = /^(-?)(\d+|\d{1,3}(?:\.\d{3})+|\d{1,3}(?:,\d{3})+)(?:[.,]0{1,2})?$/.exec(cleaned);
  if (!match) return null;
  const digits = match[2].replace(/[.,]/g, "").replace(/^0+(?=\d)/, "");
  if (digits.length > 17) return null;
  return digits === "0" ? "0" : match[1] + digits;
}

function parse(value: string) {
  const match = /^(-?)(\d+)(?:\.(\d{1,2}))?$/.exec(value);
  if (!match) throw new Error(`Số tiền không hợp lệ: ${value}`);
  return { negative: match[1] === "-", units: BigInt(match[2]), fraction: (match[3] ?? "").padEnd(2, "0") };
}

function signOf(negative: boolean, nonZero: boolean, sign: FormatMoneyOptions["sign"]): string {
  if (!nonZero || sign === "never") return "";
  if (negative) return MINUS;
  return sign === "always" ? "+" : "";
}

function groupDigits(value: bigint, separator: string): string {
  return value.toString().replace(/\B(?=(\d{3})+$)/g, separator);
}

function roundToTenths(value: bigint, unit: bigint): bigint {
  return (value * 10n + unit / 2n) / unit;
}
