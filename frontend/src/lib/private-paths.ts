/** Nhóm route `(app)`. Để riêng vì `proxy.ts` không nên nạp cả danh sách điều hướng kèm icon. */
const PRIVATE_SECTIONS = new Set([
  "dashboard", "transactions", "wallets", "budgets", "goals", "recurring", "reports", "notifications", "settings", "categories", "profile",
]);

export function isPrivatePath(pathname: string): boolean {
  return PRIVATE_SECTIONS.has(pathname.split("/")[1]);
}
