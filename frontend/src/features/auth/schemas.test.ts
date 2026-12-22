import { expect, it } from "vitest";
import { registerSchema, resetPasswordSchema } from "./schemas";

const valid = { fullName: " An ", email: " an@example.com ", password: "matkhau123", confirmPassword: "matkhau123" };
const fieldsOf = (values: object) => registerSchema.safeParse({ ...valid, ...values }).error?.issues.map(({ path }) => path[0]) ?? [];

it("nhận dữ liệu hợp lệ và cắt khoảng trắng", () =>
  expect(registerSchema.parse(valid)).toMatchObject({ fullName: "An", email: "an@example.com" }));

it.each([
  [{ fullName: "  " }, ["fullName"]],
  [{ email: "a@b" }, ["email"]],
  [{ email: "á@example.com" }, ["email"]],
  [{ password: "1234567", confirmPassword: "1234567" }, ["password"]],
  [{ password: "ậ".repeat(25), confirmPassword: "ậ".repeat(25) }, ["password"]],
  [{ password: "ậ".repeat(24), confirmPassword: "ậ".repeat(24) }, []],
  [{ confirmPassword: "khac" }, ["confirmPassword"]],
  [{ fullName: "", confirmPassword: "khac" }, ["fullName", "confirmPassword"]],
])("%j báo lỗi ở %j", (values, fields) => expect(fieldsOf(values)).toEqual(fields));

it("đặt lại mật khẩu dùng cùng quy tắc", () => {
  const fields = (newPassword: string, confirmPassword: string) =>
    resetPasswordSchema.safeParse({ newPassword, confirmPassword }).error?.issues.map(({ path }) => path[0]) ?? [];
  expect(fields("matkhau123", "matkhau123")).toEqual([]);
  expect(fields("ngan", "khac")).toEqual(["newPassword", "confirmPassword"]);
});
