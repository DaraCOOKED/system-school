"use client";

import { useEffect, useState } from "react";
import { Search } from "lucide-react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { http } from "@/lib/http";

type RequestRow = { id: number; status: string; requester_name: string; you_are: string; section: string; created_at: string; item_count: number };
const pageSize = 20;

export default function RequestsPage() {
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<RequestRow[]>([]);
  const [search, setSearch] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [refresh, setRefresh] = useState(0);
  const [success, setSuccess] = useState("");

  useEffect(() => {
    if (from && to && from > to) return;
    let active = true;
    const timer = window.setTimeout(() => {
      const params = new URLSearchParams({ page: String(page), size: String(pageSize) });
      if (status) params.set("status", status);
      if (search.trim()) params.set("search", search.trim());
      if (from) params.set("from", from);
      if (to) params.set("to", to);
      setLoading(true); setError("");
      http<RequestRow[]>(`/admin/material-requests?${params}`).then((data) => { if (active) setRows(data); })
        .catch(() => { if (active) setError("Requests could not be loaded."); })
        .finally(() => { if (active) setLoading(false); });
    }, search ? 300 : 0);
    return () => { active = false; window.clearTimeout(timer); };
  }, [status, page, search, from, to, refresh]);

  return <main>
    <PageHeading title="Material Requests" description="Review and manage submitted requests." />
    <section className="panel mb-5 space-y-4 p-4" aria-label="Request filters">
      <div className="flex flex-wrap gap-2">{[["", "All"], ["PENDING", "Pending"], ["DELAYED", "Delayed"], ["APPROVED", "Approved"], ["REJECTED", "Rejected"]].map(([value, label]) => <button key={value} type="button" aria-pressed={status === value} onClick={() => { setStatus(value); setPage(0); }} className={`btn text-sm ${status === value ? "btn-primary" : "btn-secondary"}`}>{label}</button>)}</div>
      <div className="grid gap-3 md:grid-cols-[minmax(220px,1fr)_170px_170px]">
        <label className="block text-sm font-semibold text-brand-900">Search requests<div className="relative mt-2"><Search size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted" /><input className="field field-icon-left" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Request ID or requester name" maxLength={100} /></div></label>
        <label className="block text-sm font-semibold text-brand-900">From<input className="field mt-2" type="date" value={from} max={to || undefined} onChange={(event) => { setFrom(event.target.value); setPage(0); }} /></label>
        <label className="block text-sm font-semibold text-brand-900">To<input className="field mt-2" type="date" value={to} min={from || undefined} onChange={(event) => { setTo(event.target.value); setPage(0); }} /></label>
      </div>
      {from && to && from > to && <p role="alert" className="text-sm text-red-700">The end date must be on or after the start date.</p>}
    </section>
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    {success && <p role="status" className="mb-4 rounded-lg bg-green-50 p-3 text-sm text-green-800">{success}</p>}
    <div className="panel overflow-x-auto"><table className="data-table min-w-[920px]"><thead><tr><th>Request ID</th><th>Requester</th><th>Role / position</th><th>Department</th><th>Items</th><th>Date</th><th>Status</th><th>Action</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id}><td className="font-bold text-brand-900">#{row.id}</td><td>{row.requester_name}</td><td>{row.you_are}</td><td>{row.section}</td><td>{row.item_count}</td><td>{formatDate(row.created_at)}</td><td><StatusBadge status={row.status} /></td><td className="whitespace-nowrap"><RequestPreview kind="material" id={row.id} href={`/admin/requests/${row.id}`} onDecided={() => { setSuccess(`Request #${row.id} response saved. Check email status for provider confirmation.`); setRefresh((value) => value + 1); }} /></td></tr>)}</tbody></table>{!rows.length && !error && !loading && <EmptyState>No requests match these filters.</EmptyState>}{loading && <p role="status" className="p-5 text-sm text-muted">Loading requests…</p>}</div>
    <div className="mt-5 flex items-center gap-3"><button disabled={page === 0 || loading} onClick={() => setPage(page - 1)} className="btn btn-secondary">Previous</button><span className="text-sm text-muted">Page {page + 1}</span><button disabled={loading || rows.length < pageSize} onClick={() => setPage(page + 1)} className="btn btn-secondary">Next</button></div>
  </main>;
}
