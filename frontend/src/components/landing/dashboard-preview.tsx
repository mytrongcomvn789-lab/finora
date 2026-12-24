import Image, { type StaticImageData } from "next/image";
import desktopDark from "@/assets/landing/dashboard-desktop-dark.webp";
import desktopLight from "@/assets/landing/dashboard-desktop-light.webp";
import mobileDark from "@/assets/landing/dashboard-mobile-dark.webp";
import mobileLight from "@/assets/landing/dashboard-mobile-light.webp";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const FRAME = "h-auto w-full rounded-2xl border shadow-popover";

/** Ảnh chụp trang Tổng quan theo màn hình và chế độ sáng/tối. Ảnh đang ẩn thì trình duyệt không tải. */
export function DashboardPreview() {
  const shot = (src: StaticImageData, sizes: string, className: string) => <Image src={src} alt={vi.landing.previewAlt} sizes={sizes} className={cn(FRAME, className)} />;
  return (
    <figure className="w-full">
      <div className="hidden md:block">
        {shot(desktopLight, "(min-width: 1088px) 1024px, 94vw", "dark:hidden")}
        {shot(desktopDark, "(min-width: 1088px) 1024px, 94vw", "hidden dark:block")}
      </div>
      <div className="mx-auto max-w-72 md:hidden">
        {shot(mobileLight, "288px", "dark:hidden")}
        {shot(mobileDark, "288px", "hidden dark:block")}
      </div>
      <figcaption className="mt-3 text-xs text-muted-foreground">{vi.landing.previewNote}</figcaption>
    </figure>
  );
}
