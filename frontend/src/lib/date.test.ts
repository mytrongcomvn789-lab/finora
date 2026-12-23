import { describe, expect, it } from "vitest";
import { addDays, addMonths, dateRanges, formatDate, formatDateTime, formatRelativeDate, formatRelativeTime, isDate, todayInVietnam } from "./date";

describe("date", () => {
  it("chạy ở múi giờ khác Việt Nam", () => expect(new Date().getTimezoneOffset()).toBeGreaterThan(0));

  it("đổi ngày lúc nửa đêm giờ Việt Nam", () => {
    expect(todayInVietnam(new Date("2026-12-31T16:59:59Z"))).toBe("2026-12-31");
    expect(todayInVietnam(new Date("2026-12-31T17:00:00Z"))).toBe("2027-01-01");
  });

  it("định dạng ngày không lệch do múi giờ", () => {
    expect(formatDate("2026-12-21")).toBe("21/12/2026");
    expect(formatDate("2026-12-21", "YYYY_MM_DD")).toBe("2026-12-21");
    expect(() => formatDate("21/12/2026")).toThrow();
  });

  it("hôm nay, hôm qua, kể cả qua năm mới", () => {
    expect(formatRelativeDate("2027-01-01", undefined, "2027-01-01")).toBe("Hôm nay");
    expect(formatRelativeDate("2026-12-31", undefined, "2027-01-01")).toBe("Hôm qua");
    expect(formatRelativeDate("2026-12-30", undefined, "2027-01-01")).toBe("30/12/2026");
  });

  it("hiển thị thời điểm theo giờ Việt Nam", () => {
    expect(formatDateTime("2026-12-21T09:15:00+07:00")).toBe("21/12/2026 09:15");
    expect(formatDateTime("2026-12-31T17:05:00Z")).toBe("01/01/2027 00:05");
  });

  it.each([
    ["2027-01-01T00:29:40+07:00", "Vừa xong"],
    ["2027-01-01T00:31:00+07:00", "Vừa xong"],
    ["2027-01-01T00:25:00+07:00", "5 phút trước"],
    ["2026-12-31T23:40:00+07:00", "50 phút trước"],
    ["2026-12-31T22:05:00+07:00", "Hôm qua 22:05"],
    ["2026-12-30T22:05:00+07:00", "30/12/2026 22:05"],
  ])("thời gian tương đối %s", (instant, expected) => expect(formatRelativeTime(instant, undefined, new Date("2027-01-01T00:30:00+07:00"))).toBe(expected));

  it("tính giờ trong cùng một ngày", () =>
    expect(formatRelativeTime("2027-01-01T08:10:00+07:00", undefined, new Date("2027-01-01T11:09:00+07:00"))).toBe("2 giờ trước"));

  it("cộng ngày qua tháng và năm nhuận", () => {
    expect(addDays("2028-02-28", 1)).toBe("2028-02-29");
    expect(addDays("2026-03-01", -1)).toBe("2026-02-28");
  });
});

describe("khoảng thời gian", () => {
  it("tính theo tuần bắt đầu thứ Hai và tháng trước đủ ngày", () => {
    // 01/03/2026 là Chủ nhật
    expect(dateRanges("2026-03-01")).toEqual({
      today: { from: "2026-03-01", to: "2026-03-01" },
      week: { from: "2026-02-23", to: "2026-03-01" },
      month: { from: "2026-03-01", to: "2026-03-01" },
      lastMonth: { from: "2026-02-01", to: "2026-02-28" },
    });
    expect(dateRanges("2026-01-05").lastMonth).toEqual({ from: "2025-12-01", to: "2025-12-31" });
    expect(dateRanges("2026-01-05").week.from).toBe("2026-01-05");
  });

  it.each([["2026-01-31", 1, "2026-02-28"], ["2028-01-31", 1, "2028-02-29"], ["2026-01-15", -1, "2025-12-15"], ["2026-12-01", 1, "2027-01-01"]])(
    "addMonths %s %i", (date, months, expected) => expect(addMonths(date, months)).toBe(expected));

  it.each([["2026-02-28", true], ["2026-02-30", false], ["2026-13-01", false], ["28/02/2026", false], ["", false]])(
    "isDate %s", (text, expected) => expect(isDate(text)).toBe(expected));
});
