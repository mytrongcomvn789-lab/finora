/** Mọi chuỗi giao diện nằm ở đây. */
export const vi = {
  app: {
    name: "Finora",
    description: "Quản lý thu chi, ngân sách và mục tiêu tiết kiệm của bạn ở một nơi.",
  },
  nav: {
    main: "Điều hướng chính",
    more: "Các mục khác",
    menu: "Menu",
    closeMenu: "Đóng menu",
    skipToContent: "Tới nội dung chính",
    addTransaction: "Thêm giao dịch",
    dashboard: "Tổng quan",
    transactions: "Giao dịch",
    wallets: "Ví",
    budgets: "Ngân sách",
    goals: "Mục tiêu tiết kiệm",
    recurring: "Giao dịch định kỳ",
    reports: "Báo cáo",
    notifications: "Thông báo",
    settings: "Cài đặt",
    categories: "Danh mục",
    profile: "Hồ sơ",
  },
  wireframe: {
    badge: "Bản phác",
  },
  theme: {
    label: "Giao diện",
    light: "Sáng",
    dark: "Tối",
    system: "Theo hệ thống",
  },
  date: {
    today: "Hôm nay",
    yesterday: "Hôm qua",
  },
  // Lỗi nghiệp vụ đã có thông điệp tiếng Việt từ backend; đây là lỗi backend không trả lời được
  errors: {
    network: "Không kết nối được tới máy chủ. Vui lòng kiểm tra mạng rồi thử lại.",
    unexpected: "Hệ thống gặp lỗi, vui lòng thử lại sau.",
  },
} as const;
