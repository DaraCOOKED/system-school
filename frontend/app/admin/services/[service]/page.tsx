"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { isServiceCode, type ServiceRequestRow, type ServiceSummary } from "@/features/services/api";
import { http } from "@/lib/http";

type Metrics = { upcoming?: { id: number; event_date: string; venue: string; summary: string }[]; documents?: { label: string; total: number }[]; quantities?: { originals: number; single_sided: number; double_sided: number } };

export default function ServiceOverviewPage() {
  const { service } = useParams<{ service: string }>();
  const [summary, setSummary] = useState<ServiceSummary | null>(null);
  const [metrics, setMetrics] = useState<Metrics | null>(null);
  const [recent, setRecent] = useState<ServiceRequestRow[]>([]);
  const [refresh, setRefresh] = useState(0);
  const [success, setSuccess] = useState("");
  const [error, setError] = useState("");
  useEffect(() => {
    if (!isServiceCode(service)) return;
    Promise.all([http<ServiceSummary>(`/admin/services/${service}/summary`), http<Metrics>(`/admin/services/${service}/analytics`), http<ServiceRequestRow[]>(`/admin/services/${service}?size=5`)]).then(([totals, data, rows]) => { setSummary(totals); setMetrics(data); setRecent(rows); }).catch(() => setError("Overview could not be loaded."));
  }, [service, refresh]);
  if (!isServiceCode(service)) return <PageHeading title="Service not found" />;
  const title = service === "event-support" ? "Event Support" : service === "archived-files" ? "Archived File Request" : "Copying Request";
  return <main><PageHeading title={`${title} Overview`} description="Current activity from saved requests." />
    {error && <p role="alert" className="mb-5 text-red-700">{error}</p>}{success && <p role="status" className="mb-5 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}
    <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{([["Total requests", summary?.total], ["Pending", summary?.pending], ["Approved", summary?.approved], ["Rejected", summary?.rejected]] as const).map(([label, value]) => <div className="panel panel-pad" key={label}><p className="text-sm text-muted">{label}</p><p className="mt-2 text-3xl font-bold text-brand-900">{value ?? "—"}</p></div>)}</div>
    {service === "event-support" && <section className="panel panel-pad mb-6"><h2 className="text-lg font-bold text-brand-900">Upcoming approved events</h2>{metrics?.upcoming?.length ? <ul className="mt-4 space-y-3">{metrics.upcoming.map((event) => <li key={event.id} className="border-b border-line pb-3"><RequestPreview kind={service} id={event.id} href={`/admin/services/${service}/${event.id}`} label={event.summary} readOnly /><span className="ml-2 text-sm text-muted">{event.event_date} · {event.venue || "Venue not recorded"}</span></li>)}</ul> : <EmptyState>No upcoming approved events.</EmptyState>}</section>}
    {service === "archived-files" && <section className="panel panel-pad mb-6"><h2 className="text-lg font-bold text-brand-900">Document states</h2><div className="mt-4 flex flex-wrap gap-4">{["STORED", "RETRIEVED", "DISPOSED"].map((state) => <div className="rounded-lg bg-brand-50 p-4" key={state}><p className="text-sm">{state}</p><strong className="text-2xl">{metrics?.documents?.find((item) => item.label === state)?.total ?? 0}</strong></div>)}</div><Link href={`/admin/services/${service}/files`} className="mt-4 inline-block font-semibold text-brand-700">Manage files →</Link></section>}
    {service === "copying" && <section className="panel panel-pad mb-6"><h2 className="text-lg font-bold text-brand-900">Recorded paper quantities</h2><div className="mt-4 grid gap-4 sm:grid-cols-3">{[["Original papers", metrics?.quantities?.originals], ["Single-sided", metrics?.quantities?.single_sided], ["Double-sided", metrics?.quantities?.double_sided]].map(([label, value]) => <div key={label} className="rounded-lg bg-brand-50 p-4"><p className="text-sm">{label}</p><strong className="text-2xl">{value ?? "—"}</strong></div>)}</div></section>}
    <section className="panel panel-pad"><div className="flex items-center justify-between gap-3"><h2 className="text-lg font-bold text-brand-900">Recent requests</h2><Link href={`/admin/services/${service}/requests`} className="font-semibold text-brand-700">View requests →</Link></div>{recent.length ? <ul className="mt-4 divide-y divide-line">{recent.map((row) => <li key={row.id} className="flex flex-wrap items-center justify-between gap-3 py-3"><div><RequestPreview kind={service} id={row.id} href={`/admin/services/${service}/${row.id}`} label={row.summary} onDecided={() => { setSuccess(`Request #${row.id} response saved.`); setRefresh((value) => value + 1); }} /><p className="text-sm text-muted">{row.requester_name} · {formatDate(row.created_at)}</p></div><StatusBadge status={row.status} /></li>)}</ul> : <EmptyState>No requests yet.</EmptyState>}</section>
  </main>;
}
