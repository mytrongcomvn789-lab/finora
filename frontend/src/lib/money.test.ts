import { describe, expect, it } from "vitest";
import { caretAfterDigits, cleanMoneyDraft, formatMoney, formatMoneyCompact, formatMoneyDraft, parseMoneyInput, subtractMoney } from "./money";

const plain = (text: string) => text.replaceAll("\u00a0", " ");

describe("formatMoney", () => {
  it.each([
    ["1250000.00", "1.250.000 ₫"],
    ["0.00", "0 ₫"],
    ["-0.00", "0 ₫"],
    ["999", "999 ₫"],
    ["-85000.00", "−85.000 ₫"],
    ["99999999999999999.00", "99.999.999.999.999.999 ₫"],
    ["1000.50", "1.000,50 ₫"],
  ])("%s → %s", (value, expected) => expect(plain(formatMoney(value))).toBe(expected));

  it("theo tuỳ chọn dấu và nhóm nghìn", () => {
    expect(plain(formatMoney("1250000.00", { format: "COMMA_GROUPING" }))).toBe("1,250,000 ₫");
    expect(plain(formatMoney("5000.00", { sign: "always" }))).toBe("+5.000 ₫");
    expect(plain(formatMoney("0.00", { sign: "always" }))).toBe("0 ₫");
    expect(plain(formatMoney("-5000.00", { sign: "never" }))).toBe("5.000 ₫");
  });

  it("báo lỗi thay vì hiển thị sai", () => expect(() => formatMoney("abc")).toThrow());
});

describe("formatMoneyCompact", () => {
  it.each([
    ["999999.00", "999.999 ₫"],
    ["1000000.00", "1 tr"],
    ["1234567.00", "1,2 tr"],
    ["1250000.00", "1,3 tr"],
    ["999949999.00", "999,9 tr"],
    ["999950000.00", "1 tỷ"],
    ["-3500000000.00", "−3,5 tỷ"],
    ["1234500000000.00", "1.234,5 tỷ"],
  ])("%s → %s", (value, expected) => expect(plain(formatMoneyCompact(value))).toBe(expected));

  it("theo tuỳ chọn nhóm nghìn", () =>
    expect(plain(formatMoneyCompact("1200000.00", { format: "COMMA_GROUPING" }))).toBe("1.2 tr"));
});

describe("parseMoneyInput", () => {
  it.each([
    ["1250000", "1250000"],
    ["1.250.000", "1250000"],
    ["1,250,000 ₫", "1250000"],
    ["1.250.000,00", "1250000"],
    ["1250000.00", "1250000"],
    ["−85.000", "-85000"],
    ["007", "7"],
    ["-0", "0"],
  ])("%s → %s", (text, expected) => expect(parseMoneyInput(text)).toBe(expected));

  it.each(["", "abc", "12.5", "1.25.000", "1.250,000", "1e6", "--1", "100000000000000000"])("từ chối %j", (text) =>
    expect(parseMoneyInput(text)).toBeNull());

  it("đọc lại đúng số vừa định dạng", () => {
    expect(parseMoneyInput(formatMoney("-1250000.00"))).toBe("-1250000");
    expect(parseMoneyInput(formatMoney("1250000.00", { format: "COMMA_GROUPING" }))).toBe("1250000");
  });
});

describe("ô nhập tiền", () => {
  it.each([
    ["1.2505", false, "12505"],
    ["007", false, "7"],
    ["−1.250", true, "-1250"],
    ["2−", true, "-2"],
    ["-5", false, "5"],
    ["-", true, "-"],
    ["abc", false, ""],
    ["9".repeat(18), false, null],
  ])("gõ %s", (text, allowNegative, expected) => expect(cleanMoneyDraft(text, allowNegative)).toBe(expected));

  it("nhóm nghìn trong lúc gõ và giữ vị trí con trỏ", () => {
    expect(formatMoneyDraft("-1250000", "DOT_GROUPING")).toBe("−1.250.000");
    expect(formatMoneyDraft("", "DOT_GROUPING")).toBe("");
    expect(caretAfterDigits("−1.250.000", 2)).toBe(4);
    expect(caretAfterDigits("1.250", 0)).toBe(0);
  });
});

it.each([
  ["1500000", "1250000.00", "250000.00"],
  ["0", "85000.00", "-85000.00"],
  ["-5", "-5.00", "0.00"],
  ["99999999999999999", "0.01", "99999999999999998.99"],
])("subtractMoney %s − %s", (a, b, expected) => expect(subtractMoney(a, b)).toBe(expected));
