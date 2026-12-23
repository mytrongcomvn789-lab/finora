"use client";

import dynamic from "next/dynamic";
import Link from "next/link";
import { CategoryIcon } from "@/components/categories/category-icon";
import { percentLabel, toSlices, type Slice } from "@/components/charts/chart-data";
import { Money } from "@/components/common/money";
import { SkeletonBlock } from "@/components/common/states";
import type { Overview } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { toSearch } from "@/features/transactions/filters";

const CategoryDonut = dynamic(() => import("@/components/charts/category-donut").then((module) => module.CategoryDonut), {
  ssr: false,
  loading: () => <SkeletonBlock className="mx-auto size-48 rounded-full" />,
});

/** Donut và danh sách xếp hạng; bấm một danh mục để xem các khoản chi của nó trong cùng khoảng thời gian. */
export function CategoryBreakdown({ from, to, totalExpense, expenseByCategory }: Overview) {
  const slices = toSlices(expenseByCategory);
  return (
    <>
      <CategoryDonut slices={slices} total={totalExpense} />
      <ul className="mt-4">
        {slices.map((slice) => (
          <li key={slice.category?.categoryId ?? "rest"}>
            {slice.category ? (
              <Link
                href={`/transactions${toSearch({ from, to, type: ["EXPENSE"], categoryId: slice.category.categoryId })}`}
                className="-mx-2 block rounded-lg px-2 transition-colors duration-150 hover:bg-surface"
              >
                <SliceRow {...slice} />
              </Link>
            ) : <SliceRow {...slice} />}
          </li>
        ))}
      </ul>
    </>
  );
}

function SliceRow({ name, color, total, percent, category }: Slice) {
  const { numberFormat } = useFormats();
  return (
    <span className="flex min-h-11 items-center gap-3 py-1 text-sm">
      {category
        ? <CategoryIcon icon={category.icon} color={color} className="size-8" />
        : <span aria-hidden className="mx-2.5 size-3 shrink-0 rounded-full" style={{ backgroundColor: color }} />}
      <span className="min-w-0 flex-1 truncate">{name}</span>
      <span className="text-right">
        <Money value={total} className="block font-medium" />
        <span className="text-xs text-muted-foreground tabular-nums">{percentLabel(percent, numberFormat)}</span>
      </span>
    </span>
  );
}
