import { z } from "zod";
import { vi } from "@/messages/vi";

export const categorySchema = z.object({
  name: z.string().trim().min(1, vi.categories.nameRequired).max(50, vi.common.tooLong(50)),
  type: z.enum(["INCOME", "EXPENSE"]),
  icon: z.string(),
  color: z.string(),
  description: z.string().trim().max(255, vi.common.tooLong(255)),
});

export type CategoryValues = z.infer<typeof categorySchema>;
