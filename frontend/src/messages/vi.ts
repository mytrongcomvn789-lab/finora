/** Mọi chuỗi giao diện nằm ở đây. */
export const vi = {
  app: {
    name: "Finora",
    description: "Quản lý thu chi, ngân sách và mục tiêu tiết kiệm của bạn ở một nơi.",
  },
  home: {
    eyebrow: "Đang xây dựng",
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
