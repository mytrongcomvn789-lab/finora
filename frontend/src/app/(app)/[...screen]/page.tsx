import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ThemeToggle } from "@/components/common/theme-toggle";
import { PageHeader } from "@/components/layout/page-header";
import { buttonVariants } from "@/components/ui/button";
import { findScreen } from "@/components/wireframe/screens";
import { WireframeAction, WireframeBadge, WireframeBlock } from "@/components/wireframe/wireframe";
import { cn } from "@/lib/utils";

type Props = { params: Promise<{ screen: string[] }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  return { title: findScreen((await params).screen)?.title };
}

/** Bản phác cho mọi màn hình chưa làm (G1-10). Xoá khi `SCREENS` không còn mục nào. */
export default async function WireframePage({ params }: Props) {
  const segments = (await params).screen;
  const screen = findScreen(segments);
  if (!screen) notFound();

  return (
    <>
      <PageHeader
        title={screen.title}
        titleInTopbar={!screen.child}
        actions={screen.actions?.map((label) => <WireframeAction key={label} label={label} />)}
      />
      <div className="mb-4 flex flex-wrap items-center gap-x-4 gap-y-2">
        <WireframeBadge />
        {screen.links?.map(({ label, href }) => (
          <Link key={href} href={href} className={cn(buttonVariants({ variant: "link" }), "h-11 px-0")}>{label} ›</Link>
        ))}
      </div>
      {segments[0] === "settings" && <div className="mb-6"><ThemeToggle /></div>}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-12 md:gap-6">
        {screen.blocks.map((block, index) => <WireframeBlock key={index} {...block} />)}
      </div>
    </>
  );
}
