"use client";

import { Download, FileSpreadsheet, FileText } from "lucide-react";
import { useId, useRef } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { popoverClass } from "@/components/ui/popover";
import { useExportReport } from "@/features/reports/export";
import type { ReportFilters } from "@/features/reports/filters";
import { vi } from "@/messages/vi";

const text = vi.reports;
const FORMATS = [{ format: "XLSX", label: text.excel, icon: FileSpreadsheet }, { format: "PDF", label: text.pdf, icon: FileText }] as const;

/** Nút "Xuất file": chọn Excel hoặc PDF. File lớn mất vài giây nên nút quay trong lúc chờ. */
export function ExportMenu({ filters }: { filters: ReportFilters }) {
  const id = useId();
  const menu = useRef<HTMLDivElement>(null);
  const download = useExportReport();
  return (
    <>
      <Button variant="secondary" popoverTarget={id} loading={download.isPending} className="max-md:h-11">
        <Download aria-hidden size={20} strokeWidth={1.5} />
        {text.export}
      </Button>
      <div ref={menu} id={id} popover="auto" className={popoverClass("end", "min-w-48 p-1")}>
        <ul>
          {FORMATS.map(({ format, label, icon: Icon }) => (
            <li key={format}>
              <Button
                variant="ghost"
                onClick={() => {
                  menu.current?.hidePopover();
                  download.mutate({ format, filters }, { onSuccess: ({ name }) => toast.success(text.exported(name)), onError: (error) => toast.error(error.message) });
                }}
                className="h-11 w-full justify-start px-3 font-normal"
              >
                <Icon aria-hidden size={20} strokeWidth={1.5} />
                {label}
              </Button>
            </li>
          ))}
        </ul>
      </div>
    </>
  );
}
