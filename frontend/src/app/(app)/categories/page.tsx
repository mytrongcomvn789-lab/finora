import type { Metadata } from "next";
import { CategoriesView } from "@/components/categories/categories-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.categories };

export default function CategoriesPage() {
  return <CategoriesView />;
}
