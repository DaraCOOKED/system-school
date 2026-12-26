"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { CheckCircle2, Clock3, Download, Search, XCircle } from "lucide-react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { getForm, isServiceCode, type ServiceForm, type ServiceRequestDetail, type ServiceRequestRow, type ServiceSummary } from "@/features/services/api";
import { http } from "@/lib/http";

const pageSize = 20;

function rowDetails(service: string, raw?: string) {
  if (!raw) return "—";
  try {
    const answer = JSON.parse(raw) as Record<string, string>;
    if (service === "event-support") return [answer.eventDate, answer.eventVenue].filter(Boolean).join(" · ") || "—";
    if (service === "archived-files") return [answer.filingType, answer.academicYear].filter(Boolean).join(" · ") || "—";
    return `Original ${answer.originalPapers ?? "—"} · Single ${answer.oneSidedPapers ?? "—"} · Double ${answer.twoSidedPapers ?? "—"}`;
  } catch { return "—"; }
}

export default function ServiceDashboardPage() {
  const { service } = useParams<{ service: string }>();
  const [form, setForm] = useState<ServiceForm | null>(null);
  const [summary, setSummary] = useState<ServiceSummary | null>(null);
  const [rows, setRows] = useState<ServiceRequestRow[]>([]);
  const [status, setStatus] = useState("");
  const [search, setSearch] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [extra, setExtra] = useState<Record<string, string>>({});
  const [selected, setSelected] = useState<ServiceRequestDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!isServiceCode(service)) return;
    let active = true;
    Promise.all([getForm(service), http<ServiceSummary>(`/admin/services/${service}/summary`)])
      .then(([definition, totals]) => { if (active) { setForm(definition); setSummary(totals); } })
      .catch(() => { if (active) setError("Service dashboard could not be loaded."); });
    return () => { active = false; };
  }, [service]);

  useEffect(() => {
    if (!isServiceCode(service) || from && to && from > to) return;
    let active = true;
    const timer = window.setTimeout(() => {
      setLoading(true); setError("");
      http<ServiceRequestRow[]>(`/admin/services/${service}?${filters(true)}`)
        .then((data) => { if (active) setRows(data); })
        .catch(() => { if (active) setError("Requests could not be loaded."); })
        .finally(() => { if (active) setLoading(false); });
    }, search ? 300 : 0);
    return () => { active = false; window.clearTimeout(timer); };
  }, [service, status, search, from, to, page, extra]);

  function filters(paginated: boolean) {
    const params = new URLSearchParams();
    if (status) params.set("status", status);
    if (search.trim()) params.set("search", search.trim());
    if (from) params.set("from", from);
    if (to) params.set("to", to);
    Object.entries(extra).forEach(([key, value]) => { if (value) params.set(key, value); });
    if (paginated) { params.set("page", String(page)); params.set("size", String(pageSize)); }
    return params;
  }

  async function download() {
    if (!isServiceCode(service)) return;
    setExporting(true); setError("");
    try {
      const response = await fetch(`/api/admin/services/${service}/export.xlsx?${filters(false)}`, { credentials: "same-origin" });
      if (!response.ok) throw Error("Export failed.");
      const url = URL.createObjectURL(await response.blob());
      const link = document.createElement("a"); link.href = url; link.download = `${service}-requests.xlsx`; link.click();
      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch { setError("Excel export could not be downloaded."); }
    finally { setExporting(false); }
  }

  if (!isServiceCode(service)) return <main><PageHeading title="Service not found" /><Link href="/admin" className="btn btn-secondary">Back to dashboard</Link></main>;
  const extraKeys = service === "event-support" ? ["eventType"] : service === "archived-files" ? ["requestType", "filingType", "academicYear"] : ["role"];
  const extraFields = extraKeys.map((key) => form?.sections.flatMap((section) => section.fields).find((field) => field.key === key)).filter((field) => field?.options);
  const stats = [["Total requests", summary?.total ?? "—", Search], ["Pending", summary?.pending ?? "—", Clock3], ["Approved", summary?.approved ?? "—", CheckCircle2], ["Rejected", summary?.rejected ?? "—", XCircle]] as const;
  return <main id="overview" tabIndex={-1}>
    <PageHeading title={service === "event-support" ? "Event Requests" : service === "archived-files" ? "File Requests" : "Copying Requests"} description="Search and review submitted requests." action={<button className="btn btn-secondary" disabled={exporting || loading || !form} onClick={download}><Download size={17} />{exporting ? "Exporting…" : "Export Excel"}</button>} />
    <div id="reports" tabIndex={-1} className="mb-6 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">{stats.map(([label, value, Icon]) => <div key={label} className="panel panel-pad flex items-center gap-4"><span className="grid size-11 place-items-center rounded-lg bg-brand-50 text-brand-700"><Icon size={21} /></span><div><p className="text-sm text-muted">{label}</p><p className="text-2xl font-bold text-brand-900">{value}</p></div></div>)}</div>
    <section id="requests" tabIndex={-1} className="panel mb-5 space-y-4 p-4" aria-label="Request filters"><div className="flex flex-wrap gap-2">{[["", "All"], ["PENDING", "Pending"], ["APPROVED", "Approved"], ["REJECTED", "Rejected"]].map(([key, label]) => <button type="button" key={key} aria-pressed={status === key} className={`btn text-sm ${status === key ? "btn-primary" : "btn-secondary"}`} onClick={() => { setStatus(key); setPage(0); }}>{label}</button>)}</div><div className="grid gap-3 md:grid-cols-[minmax(220px,1fr)_170px_170px]"><label className="text-sm font-semibold">Search<input className="field mt-2" placeholder="ID, requester or summary" maxLength={100} value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} /></label><label className="text-sm font-semibold">From<input className="field mt-2" type="date" value={from} max={to || undefined} onChange={(event) => { setFrom(event.target.value); setPage(0); }} /></label><label className="text-sm font-semibold">To<input className="field mt-2" type="date" value={to} min={from || undefined} onChange={(event) => { setTo(event.target.value); setPage(0); }} /></label></div><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">{extraFields.map((field) => field && <label key={field.key} className="text-sm font-semibold">{field.label}<select className="field mt-2" value={extra[field.key] || ""} onChange={(event) => { setExtra((current) => ({ ...current, [field.key]: event.target.value })); setPage(0); }}><option value="">All</option>{field.options?.map((option) => <option key={option}>{option}</option>)}</select></label>)}</div>{from && to && from > to && <p role="alert" className="text-sm text-red-700">The end date must be on or after the start date.</p>}</section>
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div id="request-list" tabIndex={-1} className="panel overflow-x-auto"><table className="data-table min-w-[900px]"><thead><tr><th>Reference</th><th>Requester</th><th>Request</th><th>Details</th><th>Submitted</th><th>Status</th><th>Action</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id} className="group"><td className="font-bold text-brand-900">#{row.id}</td><td>{row.requester_name}</td><td className="relative max-w-72 truncate" title={row.summary}>{row.summary}<span className="pointer-events-none absolute z-10 hidden rounded bg-brand-900 px-2 py-1 text-xs text-white group-hover:block">{row.summary}</span></td><td className="text-sm">{rowDetails(service, row.answers)}</td><td>{formatDate(row.created_at)}</td><td><StatusBadge status={row.status} /></td><td><button className="font-semibold text-brand-700" onClick={() => http<ServiceRequestDetail>(`/admin/services/${service}/${row.id}`).then(setSelected).catch(() => setError("Preview could not be loaded."))}>Preview details</button></td></tr>)}</tbody></table>{loading && <p role="status" className="p-5 text-muted">Loading requests…</p>}{!loading && !rows.length && !error && <EmptyState>No requests match these filters.</EmptyState>}</div>
    <div className="mt-5 flex items-center gap-3"><button className="btn btn-secondary" disabled={loading || page === 0} onClick={() => setPage(page - 1)}>Previous</button><span className="text-sm text-muted">Page {page + 1}</span><button className="btn btn-secondary" disabled={loading || rows.length < pageSize} onClick={() => setPage(page + 1)}>Next</button></div>
    {selected && <div className="fixed inset-0 z-50 flex justify-end bg-black/50" onClick={() => setSelected(null)}><section role="dialog" aria-modal="true" aria-label="Request preview" className="h-full w-full max-w-lg overflow-y-auto bg-white p-6" onClick={(event) => event.stopPropagation()}><button className="btn btn-secondary mb-5" onClick={() => setSelected(null)}>Close</button><h2 className="text-xl font-bold">Request #{selected.id}</h2><p className="mt-2">{selected.requester_name} · {selected.requester_email}</p><div className="mt-4 space-y-3">{Object.entries(selected.answers).map(([key, value]) => <div key={key}><strong className="text-sm">{key}</strong><p>{Array.isArray(value) ? value.join(", ") : String(value)}</p></div>)}</div><Link href={`/admin/services/${service}/${selected.id}`} className="btn btn-primary mt-5">Open full request and decide</Link></section></div>}
  </main>;
}
