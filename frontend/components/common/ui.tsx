import type { ReactNode } from "react";
import { BadgeCheck, LockKeyhole } from "lucide-react";

export function PageHeading({ title, description, action }: { title: string; description?: string; action?: ReactNode }) {
  return <header className="mb-7 flex flex-wrap items-start justify-between gap-4"><div><h1 className="page-title">{title}</h1>{description && <p className="page-subtitle">{description}</p>}</div>{action}</header>;
}

export function StatusBadge({ status }: { status: string }) {
  const tone = status === "APPROVED" || status === "In stock" || status === "RESTOCK" ? "bg-emerald-50 text-emerald-800" : status === "PENDING" || status === "DELAYED" || status === "Low stock" ? "bg-orange-50 text-amber-900" : status === "REJECTED" || status === "Out of stock" || status === "REQUEST_APPROVED" ? "bg-red-50 text-red-800" : "bg-brand-50 text-brand-900";
  const labels: Record<string, string> = { RESTOCK: "Stock in", REQUEST_APPROVED: "Stock out", INITIAL: "Initial stock" };
  return <span className={`inline-flex rounded-full px-3 py-1 text-xs font-bold ${tone}`}>{labels[status] ?? status.replaceAll("_", " ").toLowerCase().replace(/^./, (first) => first.toUpperCase())}</span>;
}

export function EmptyState({ children }: { children: ReactNode }) {
  return <p className="p-8 text-center text-muted">{children}</p>;
}

export function RequesterProfile({ name, email }: { name: string; email: string }) {
  const initials = name.trim().split(/\s+/).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
  return <section className="rounded-xl border border-line bg-brand-50 p-4 sm:p-5" aria-label="Signed-in requester">
    <div className="flex items-center gap-4">
      <span aria-hidden="true" className="grid size-12 shrink-0 place-items-center rounded-full bg-brand-900 text-sm font-bold text-white">{initials}</span>
      <div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><p className="truncate font-bold text-brand-900">{name}</p><span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-800"><BadgeCheck size={15} />Verified account</span></div><p className="truncate text-sm text-muted">{email}</p></div>
      <LockKeyhole aria-hidden="true" size={18} className="shrink-0 text-brand-700" />
    </div>
    <p className="mt-3 text-xs text-muted">Automatically provided by your signed-in account.</p>
  </section>;
}

export function formatDate(value?: string | null) {
  if (!value) return "—";
  const normalized = /(?:Z|[+-]\d\d:?\d\d)$/.test(value) ? value : `${value.replace(" ", "T")}Z`;
  const date = new Date(normalized);
  return Number.isNaN(date.valueOf()) ? "—" : new Intl.DateTimeFormat("en-GB", { timeZone: "Asia/Phnom_Penh", day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" }).format(date);
}
