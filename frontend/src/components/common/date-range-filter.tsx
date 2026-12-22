"use client";

import { useState } from "react";
import { DatePicker } from "@/components/common/date-picker";
import { Select } from "@/components/ui/select";
import { dateRanges, type DateRange } from "@/lib/date";
import { vi } from "@/messages/vi";

const text = vi.date;
type RangeName = keyof typeof text.ranges;

function nameOf({ from, to }: DateRange): RangeName {
  if (!from && !to) return "all";
  const match = Object.entries(dateRanges()).find(([, range]) => range.from === from && range.to === to);
  return (match?.[0] as RangeName | undefined) ?? "custom";
}

/** Chọn nhanh khoảng thời gian; "Tuỳ chọn" mở thêm hai ô ngày. */
export function DateRangeFilter({ value, onChange }: { value: DateRange; onChange: (range: DateRange) => void }) {
  const [customOpen, setCustomOpen] = useState(false);
  const name = customOpen ? "custom" : nameOf(value);
  return (
    <>
      <Select
        aria-label={text.range}
        value={name}
        onChange={(event) => {
          const next = event.target.value as RangeName;
          setCustomOpen(next === "custom");
          if (next !== "custom") onChange(next === "all" ? {} : dateRanges()[next]);
        }}
        className="max-md:h-11"
      >
        {Object.entries(text.ranges).map(([range, label]) => <option key={range} value={range}>{label}</option>)}
      </Select>
      {name === "custom" && (
        <>
          <DatePicker label={text.from} value={value.from ?? ""} max={value.to} onChange={(from) => { setCustomOpen(true); onChange({ ...value, from }); }} />
          <DatePicker label={text.to} value={value.to ?? ""} min={value.from} onChange={(to) => { setCustomOpen(true); onChange({ ...value, to }); }} />
        </>
      )}
    </>
  );
}
