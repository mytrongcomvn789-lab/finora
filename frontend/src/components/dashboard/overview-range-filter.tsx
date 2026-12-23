"use client";

import { DatePicker } from "@/components/common/date-picker";
import { Select } from "@/components/ui/select";
import { RANGES, type OverviewRange, type RangeName } from "@/features/reports/range";
import { dateRanges } from "@/lib/date";
import { vi } from "@/messages/vi";

const text = vi.date;

/** "Tuỳ chọn" bắt đầu từ tháng này rồi người dùng đổi từng ngày. */
export function OverviewRangeFilter({ value, onChange }: { value: OverviewRange; onChange: (range: OverviewRange) => void }) {
  return (
    <div className="flex flex-wrap items-center gap-2">
      <Select
        aria-label={text.range}
        value={value.range}
        onChange={(event) => {
          const range = event.target.value as RangeName;
          onChange(range === "CUSTOM" ? { range, ...dateRanges().month } : { range });
        }}
        className="max-md:h-11"
      >
        {RANGES.map((range) => <option key={range} value={range}>{vi.dashboard.ranges[range]}</option>)}
      </Select>
      {value.range === "CUSTOM" && (
        <>
          <DatePicker label={text.from} value={value.from} max={value.to} onChange={(from) => onChange({ ...value, from })} />
          <DatePicker label={text.to} value={value.to} min={value.from} onChange={(to) => onChange({ ...value, to })} />
        </>
      )}
    </div>
  );
}
