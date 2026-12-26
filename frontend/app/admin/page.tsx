"use client";

import Link from "next/link";
import { Archive, ArrowRight, CalendarDays, Copy, Package } from "lucide-react";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { type ServiceCode, type ServiceRequestRow } from "@/features/services/api";
import { http } from "@/lib/http";

const services = [
  { title: "Material Request", detail: "Manage requests and inventory", icon: Package, href: "/admin/material-overview" },
  { title: "Event Support", detail: "Support for School of Business events", icon: CalendarDays, href: "/admin/services/event-support" },
  { title: "Archived File Request", detail: "Access to archived records", icon: Archive, href: "/admin/services/archived-files" },
  { title: "Copying Request", detail: "Document copying services", icon: Copy, href: "/admin/services/copying" },
];

export default function AdminPage() {
  const [counts, setCounts] = useState<{ pending: number; delayed: number } | null>(null);
  const [recent, setRecent] = useState<{ id: number; kind: "material" | ServiceCode; requester_name: string; status: string; created_at: string }[]>([]);
  const [recentLoading, setRecentLoading] = useState(true);
  const [recentError, setRecentError] = useState("");
  const [refresh, setRefresh] = useState(0);
  const [success, setSuccess] = useState("");
  useEffect(() => {
    let active = true;
    http<{ pending: number; delayed: number }>("/admin/dashboard/summary").then((data) => { if (active) setCounts(data); }).catch(() => { if (active) setCounts(null); });
    setRecentLoading(true); setRecentError("");
    const kinds = ["material", "event-support", "archived-files", "copying"] as const;
    Promise.all(kinds.map((kind) => kind === "material"
      ? http<{ id: number; requester_name: string; status: string; created_at: string }[]>("/admin/material-requests?size=5")
      : http<ServiceRequestRow[]>(`/admin/services/${kind}?size=5`)))
      .then((groups) => { if (active) setRecent(groups.flatMap((group, index) => group.map((row) => ({ id: row.id, requester_name: row.requester_name, status: row.status, created_at: row.created_at, kind: kinds[index] }))).sort((a, b) => Date.parse(b.created_at) - Date.parse(a.created_at)).slice(0, 8)); })
      .catch(() => { if (active) setRecentError("Recent requests could not be loaded."); })
      .finally(() => { if (active) setRecentLoading(false); });
    return () => { active = false; };
  }, [refresh]);
  const title = { material: "Material Request", "event-support": "Event Support", "archived-files": "Archived File Request", copying: "Copying Request" };
  return <main><PageHeading title="Dashboard" description="Manage School of Business request services." /><h2 className="mb-4 text-lg font-bold text-brand-900">Request services</h2><div className="grid gap-4 md:grid-cols-2">{services.map(({ title, detail, icon: Icon, href }) => <div key={title} className="panel panel-pad flex min-h-44 flex-col justify-between border-[#f58220]"><div className="flex items-start gap-4"><span className="grid size-12 shrink-0 place-items-center rounded-xl bg-orange-50 text-[#b45100]"><Icon size={25} /></span><div><h3 className="font-bold text-brand-900">{title}</h3><p className="mt-1 text-sm text-muted">{detail}</p></div></div><div className="mt-6 flex items-center justify-between"><Link href={href} className="btn btn-primary">Open service<ArrowRight size={16} /></Link>{title === "Material Request" && counts && <span className="text-sm font-semibold text-[#a94e00]">{counts.pending} pending · {counts.delayed} delayed</span>}</div></div>)}</div>
    <section className="panel mt-6 overflow-hidden"><h2 className="border-b border-line px-5 py-4 text-lg font-bold text-brand-900">Recent requests</h2>{success && <p role="status" className="mx-5 mt-4 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}{recentError && <p role="alert" className="p-5 text-sm text-red-700">{recentError}</p>}{recentLoading ? <p role="status" className="p-5 text-sm text-muted">Loading recent requests…</p> : recent.length ? <ul className="divide-y divide-line">{recent.map((row) => { const href = row.kind === "material" ? `/admin/requests/${row.id}` : `/admin/services/${row.kind}/${row.id}`; return <li key={`${row.kind}-${row.id}`} className="flex flex-wrap items-center justify-between gap-3 px-5 py-3"><div><p className="text-xs text-muted">{title[row.kind]} · {formatDate(row.created_at)}</p><RequestPreview kind={row.kind} id={row.id} href={href} label={`View request #${row.id}`} onDecided={() => { setSuccess(`Request #${row.id} response saved.`); setRefresh((value) => value + 1); }} /><p className="text-sm text-muted">{row.requester_name}</p></div><StatusBadge status={row.status} /></li>; })}</ul> : !recentError && <EmptyState>No requests yet.</EmptyState>}</section>
  </main>;
}
