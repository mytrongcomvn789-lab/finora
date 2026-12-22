import Link from "next/link";
import { WireframeBadge, WireframeBlock } from "./wireframe";

type AuthWireframeProps = { title: string; blocks: string[]; links: { label: string; href: string }[] };

/** Bản phác trang xác thực, thay bằng form thật ở giai đoạn 2. */
export function AuthWireframe({ title, blocks, links }: AuthWireframeProps) {
  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        <WireframeBadge />
      </div>
      {blocks.map((label) => <WireframeBlock key={label} label={label} height="sm" />)}
      <div className="flex flex-wrap justify-between gap-x-4 text-sm">
        {links.map(({ label, href }) => (
          <Link key={href} href={href} className="flex min-h-11 items-center text-accent-text hover:underline">{label}</Link>
        ))}
      </div>
    </div>
  );
}
