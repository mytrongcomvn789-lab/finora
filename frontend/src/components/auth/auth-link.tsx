import Link from "next/link";

export function AuthLink({ href, children }: { href: string; children: React.ReactNode }) {
  return <Link href={href} className="flex min-h-11 items-center text-accent-text hover:underline">{children}</Link>;
}
