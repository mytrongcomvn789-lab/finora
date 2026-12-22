import { describe, expect, it } from "vitest";
import { addDays, formatDate, formatDateTime, formatRelativeDate, todayInVietnam } from "./date";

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

  it("cộng ngày qua tháng và năm nhuận", () => {
    expect(addDays("2028-02-28", 1)).toBe("2028-02-29");
    expect(addDays("2026-03-01", -1)).toBe("2026-02-28");
  });
});
