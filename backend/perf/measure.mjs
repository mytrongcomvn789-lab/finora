// Đo thời gian phản hồi của các API đọc với dữ liệu từ seed.sql (docs/ARCHITECTURE.md §14.4).
//   node perf/measure.mjs register   đăng ký người dùng mẫu, chạy trước seed.sql
//   node perf/measure.mjs            đo
const base = `${process.env.PERF_URL ?? "http://localhost:8081"}/api/v1`;
const account = { email: "perf@example.com", password: "matkhau-perf-123" };
const cookies = new Map();

async function call(method, path, body) {
  const headers = { "Content-Type": "application/json", cookie: [...cookies].map((pair) => pair.join("=")).join("; ") };
  if (cookies.has("XSRF-TOKEN")) headers["X-XSRF-TOKEN"] = cookies.get("XSRF-TOKEN");
  const start = performance.now();
  const response = await fetch(base + path, { method, headers, body: body && JSON.stringify(body) });
  const bytes = await response.arrayBuffer();
  const time = performance.now() - start;
  for (const line of response.headers.getSetCookie()) {
    const [name, value] = line.split(";")[0].split("=");
    if (/Max-Age=0/i.test(line)) cookies.delete(name);
    else cookies.set(name, value);
  }
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${Buffer.from(bytes)}`);
  return { time, bytes, json: () => JSON.parse(Buffer.from(bytes)) };
}

await call("GET", "/auth/csrf");
if (process.argv[2] === "register") {
  await call("POST", "/auth/register", { ...account, fullName: "Người dùng mẫu", confirmPassword: account.password });
  process.exit();
}
await call("POST", "/auth/login", account);

const get = async (path) => (await call("GET", path)).json();
const wallet = (await get("/wallets")).items?.[0].id ?? (await get("/wallets"))[0].id;
const category = (await get("/categories?type=EXPENSE"))[0].id;
const [budget] = await get("/budgets");
const [goal] = await get("/savings-goals");
const [rule] = await get("/recurring-transactions");
const today = new Date().toISOString().slice(0, 10);
const year = `from=${Number(today.slice(0, 4)) - 1}${today.slice(4)}&to=${today}`;
const fiveYears = `from=${Number(today.slice(0, 4)) - 4}-01-01&to=${today}`;

const paths = {
  "Tổng quan, tháng này": "/reports/overview",
  "Tổng quan, 5 năm": `/reports/overview?range=CUSTOM&${fiveYears}`,
  "Giao dịch, trang đầu": "/transactions",
  "Giao dịch, trang 2000": "/transactions?page=2000",
  "Giao dịch, xếp theo số tiền": "/transactions?sort=amount,desc",
  "Giao dịch, tìm chữ thường gặp": `/transactions?q=${encodeURIComponent("phở")}`,
  "Giao dịch, tìm chữ không có": "/transactions?q=khongcogi",
  "Giao dịch, theo ví": `/transactions?walletId=${wallet}`,
  "Giao dịch, theo danh mục": `/transactions?categoryId=${category}`,
  "Ví": "/wallets",
  "Danh mục": "/categories?status=ALL",
  "Ngân sách (13)": "/budgets",
  "Ngân sách, 12 kỳ": `/budgets/${budget.id}?periods=12`,
  "Mục tiêu": "/savings-goals",
  "Mục tiêu, lịch sử": `/savings-goals/${goal.id}/contributions`,
  "Định kỳ (20)": "/recurring-transactions",
  "Định kỳ, lịch sử": `/recurring-transactions/${rule.id}/executions`,
  "Thông báo": "/notifications",
  "Thông báo, số chưa đọc": "/notifications/unread-count",
  "Báo cáo thu chi, 1 năm": `/reports/income-expense?${year}`,
  "Báo cáo thu chi, 5 năm": `/reports/income-expense?${fiveYears}`,
  "Báo cáo danh mục, 5 năm": `/reports/category?categoryType=EXPENSE&${fiveYears}`,
  "Báo cáo dòng tiền, 5 năm": `/reports/cash-flow?${fiveYears}`,
  "Báo cáo ví, 1 năm": `/reports/wallet?walletId=${wallet}&${year}`,
  "Báo cáo ví, 5 năm": `/reports/wallet?walletId=${wallet}&${fiveYears}`,
};
const rows = [];
for (const [name, path] of Object.entries(paths)) {
  const times = [];
  let bytes = 0;
  for (let i = 0; i < 25; i++) {
    const result = await call("GET", path);
    if (i >= 5) times.push(result.time); // 5 lần đầu để JVM khởi động
    bytes = result.bytes.byteLength;
  }
  times.sort((a, b) => a - b);
  rows.push({ API: name, "p50 (ms)": Math.round(times[9]), "p95 (ms)": Math.round(times[18]), KB: Math.round(bytes / 1024) });
}
console.table(rows);
