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
/** `NUMERIC(19,2)` chứa được 17 chữ số phần nguyên. */
const MAX_DIGITS = 17;

export type FormatMoneyOptions = {
  format?: NumberFormat;
  /** `auto`: chỉ hiện dấu trừ; `always`: thêm dấu cộng cho số dương; `never`: bỏ dấu. */
  sign?: "auto" | "always" | "never";
};

/** `"0.00"` từ API. */
export const isZero = (amount: string) => /^0(\.0+)?$/.test(amount);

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
  if (digits.length > MAX_DIGITS) return null;
  return digits === "0" ? "0" : match[1] + digits;
}

/** Nội dung ô đang gõ → chuỗi chữ số (`"-1250000"`). Quá dài thì trả `null`, tức là không nhận phím vừa gõ. */
export function cleanMoneyDraft(text: string, allowNegative: boolean): string | null {
  const digits = text.replace(/\D/g, "").replace(/^0+(?=\d)/, "");
  if (digits.length > MAX_DIGITS) return null;
  // Dấu trừ đứng đâu cũng nhận: con trỏ có thể đang ở trước dấu khi người dùng gõ tiếp
  return (allowNegative && /[-\u2212]/.test(text) ? "-" : "") + digits;
}

/** `"-1250000"` → `−1.250.000`, để hiện trong ô nhập. */
export function formatMoneyDraft(draft: string, format: NumberFormat): string {
  const negative = draft.startsWith("-");
  const digits = negative ? draft.slice(1) : draft;
  return (negative ? MINUS : "") + digits.replace(/\B(?=(\d{3})+$)/g, SEPARATORS[format].group);
}

/** Vị trí con trỏ ngay sau chữ số thứ `digits`. */
export function caretAfterDigits(shown: string, digits: number): number {
  let position = shown.startsWith(MINUS) ? 1 : 0;
  for (let seen = 0; seen < digits && position < shown.length; position++) {
    if (/\d/.test(shown[position])) seen++;
  }
  return position;
}

/** `a − b`, chỉ để xem trước; số chính thức do backend tính. */
export function subtractMoney(a: string, b: string): string {
  return fromCents(toCents(a) - toCents(b));
}

/** `a + b`, cũng chỉ để xem trước. */
export function addMoney(a: string, b: string): string {
  return fromCents(toCents(a) + toCents(b));
}

function fromCents(cents: bigint): string {
  const size = cents < 0n ? -cents : cents;
  return `${cents < 0n ? "-" : ""}${size / 100n}.${(size % 100n).toString().padStart(2, "0")}`;
}

function toCents(value: string): bigint {
  const { negative, units, fraction } = parse(value);
  const cents = units * 100n + BigInt(fraction);
  return negative ? -cents : cents;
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
