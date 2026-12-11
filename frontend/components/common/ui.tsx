import type { ReactNode } from "react";

export function PageHeading({ title, description, action }: { title: string; description?: string; action?: ReactNode }) {
  return <header className="mb-7 flex flex-wrap items-start justify-between gap-4"><div><h1 className="page-title">{title}</h1>{description && <p className="page-subtitle">{description}</p>}</div>{action}</header>;
}

export function StatusBadge({ status }: { status: string }) {
  const tone = status === "APPROVED" || status === "In stock" ? "bg-emerald-50 text-emerald-800" : status === "PENDING" || status === "Low stock" ? "bg-orange-50 text-amber-900" : status === "REJECTED" || status === "Out of stock" ? "bg-red-50 text-red-800" : "bg-brand-50 text-brand-900";
  return <span className={`inline-flex rounded-full px-3 py-1 text-xs font-bold ${tone}`}>{status.replaceAll("_", " ").toLowerCase().replace(/^./, (first) => first.toUpperCase())}</span>;
}

export function EmptyState({ children }: { children: ReactNode }) {
  return <p className="p-8 text-center text-muted">{children}</p>;
}

export function formatDate(value?: string | null) {
  if (!value) return "—";
  const normalized = /(?:Z|[+-]\d\d:?\d\d)$/.test(value) ? value : `${value.replace(" ", "T")}Z`;
  const date = new Date(normalized);
  return Number.isNaN(date.valueOf()) ? "—" : new Intl.DateTimeFormat("en-GB", { timeZone: "Asia/Phnom_Penh", day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" }).format(date);
}
