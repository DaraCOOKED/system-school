"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";

type RequestRow = { id: number; status: string; requester_name: string; created_at: string; item_count: number };
export default function RequestsPage() {
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<RequestRow[]>([]);
  const [search, setSearch] = useState("");
  const [error, setError] = useState("");
  useEffect(() => { setError(""); http<RequestRow[]>(`/admin/material-requests?page=${page}&size=20${status ? `&status=${status}` : ""}`).then(setRows).catch(() => setError("Requests could not be loaded.")); }, [status, page]);
  const filtered = rows.filter((row) => `${row.id} ${row.requester_name}`.toLowerCase().includes(search.toLowerCase()));
  return <main><PageHeading title="Material Requests" description="Review and manage submitted requests." /><div className="panel mb-5 flex flex-wrap items-end justify-between gap-4 p-4"><div className="flex flex-wrap gap-2" aria-label="Request status">{["", "PENDING", "DELAYED", "APPROVED", "REJECTED"].map((value) => <button key={value} aria-pressed={status === value} onClick={() => { setStatus(value); setPage(0); }} className={`btn ${status === value ? "btn-primary" : "btn-secondary"}`}>{value || "All"}</button>)}</div><label className="block text-sm font-semibold text-brand-900">Search this page<input className="field mt-2" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Request ID or requester" /></label></div>{error && <p role="alert" className="mb-4 text-red-700">{error}</p>}<div className="panel overflow-x-auto"><table className="data-table min-w-[650px]"><thead><tr><th>Request</th><th>Requester</th><th>Items</th><th>Date</th><th>Status</th><th>Action</th></tr></thead><tbody>{filtered.map((row) => <tr key={row.id}><td className="font-bold text-brand-900">#{row.id}</td><td>{row.requester_name}</td><td>{row.item_count}</td><td>{formatDate(row.created_at)}</td><td><StatusBadge status={row.status} /></td><td><Link className="font-bold text-brand-700" href={`/admin/requests/${row.id}`}>View details</Link></td></tr>)}</tbody></table>{!filtered.length && !error && <EmptyState>No requests found on this page.</EmptyState>}</div><div className="mt-5 flex items-center gap-3"><button disabled={page === 0} onClick={() => setPage(page - 1)} className="btn btn-secondary">Previous</button><span className="text-sm text-muted">Page {page + 1}</span><button disabled={rows.length < 20} onClick={() => setPage(page + 1)} className="btn btn-secondary">Next</button></div></main>;
}
