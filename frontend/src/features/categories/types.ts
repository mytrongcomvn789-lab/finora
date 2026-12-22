export type CategoryType = "INCOME" | "EXPENSE";

export type Category = {
  id: number;
  name: string;
  type: CategoryType;
  icon: string;
  color: string;
  description: string | null;
  isDefault: boolean;
  /** Danh mục "Khác": không xoá, lưu trữ hay đổi loại được. */
  isSystem: boolean;
  status: "ACTIVE" | "ARCHIVED";
  createdAt: string;
  updatedAt: string;
};

export type SaveCategory = { name: string; type: CategoryType; icon: string; color: string; description: string };
