/** API_SPECIFICATION.md §13. */
export type NotificationType =
  | "BUDGET_NEAR_LIMIT"
  | "BUDGET_EXCEEDED"
  | "GOAL_COMPLETED"
  | "RECURRING_UPCOMING"
  | "RECURRING_PENDING_CONFIRMATION"
  | "RECURRING_EXPIRED"
  | "RECURRING_FAILED"
  | "ACCOUNT_PASSWORD_CHANGED"
  | "ACCOUNT_PASSWORD_RESET";

export type Notification = {
  id: number;
  type: NotificationType;
  title: string;
  body: string;
  /** Trang liên quan trong app, ví dụ `/budgets/7`. */
  link: string | null;
  isRead: boolean;
  createdAt: string;
};

export type NotificationFilters = { unreadOnly: boolean; /** Đếm từ 0. */ page: number };
