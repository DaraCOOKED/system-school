import Link from "next/link";
import { strings } from "@/lib/strings";

export function BrandLogo({ linked = false }: { linked?: boolean }) {
  const content = <span className="inline-flex items-center gap-3 text-brand-900"><span className="grid size-12 place-items-center rounded-full border-2 border-brand-600 bg-brand-50 text-lg font-bold tracking-tight">PSE</span><span className="flex flex-col leading-tight"><strong className="text-base font-semibold">{strings.school}</strong><span className="text-sm text-muted">{strings.department}</span></span></span>;
  return linked ? <Link href="/" aria-label="PSE Institute home">{content}</Link> : content;
}
