import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { PageHeader } from "@/components/layout/page-header";
import { findScreen } from "@/components/wireframe/screens";
import { WireframeAction, WireframeBadge, WireframeBlock } from "@/components/wireframe/wireframe";

type Props = { params: Promise<{ screen: string[] }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  return { title: findScreen((await params).screen)?.title };
}

/** Bản phác cho mọi màn hình chưa làm (G1-10). Xoá khi `SCREENS` không còn mục nào. */
export default async function WireframePage({ params }: Props) {
  const screen = findScreen((await params).screen);
  if (!screen) notFound();

  return (
    <>
      <PageHeader
        title={screen.title}
        titleInTopbar
        actions={screen.actions?.map((label) => <WireframeAction key={label} label={label} />)}
      />
      <div className="mb-4"><WireframeBadge /></div>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-12 md:gap-6">
        {screen.blocks.map((block, index) => <WireframeBlock key={index} {...block} />)}
      </div>
    </>
  );
}
