"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { http } from "@/lib/http";

type RequestRow = { id: number; status: string; requester_name: string; created_at: string; item_count: number };
export default function RequestsPage() {
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<RequestRow[]>([]);
  const [error, setError] = useState("");
  useEffect(() => {
    setError("");
    http<RequestRow[]>(`/admin/material-requests?page=${page}&size=20${status ? `&status=${status}` : ""}`)
      .then(setRows).catch(() => setError("Requests could not be loaded."));
  }, [status, page]);
  return <main><h1 className="text-3xl font-semibold text-brand-900">Requests</h1><div className="mt-6 flex flex-wrap gap-2">{["", "PENDING", "APPROVED", "REJECTED"].map((value) => <button key={value} aria-pressed={status === value} onClick={() => { setStatus(value); setPage(0); }} className={`min-h-10 rounded-lg border px-4 text-sm ${status === value ? "border-brand-600 bg-brand-50 text-brand-900" : "border-line bg-white"}`}>{value || "All"}</button>)}</div><div className="mt-6 overflow-x-auto rounded-xl border border-line bg-white"><table className="w-full min-w-[560px] text-left text-sm"><thead className="bg-brand-50"><tr><th className="p-4">Reference</th><th className="p-4">Requester</th><th className="p-4">Items</th><th className="p-4">Status</th><th className="p-4">Open</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id} className="border-t border-line"><td className="p-4">#{row.id}</td><td className="p-4">{row.requester_name}</td><td className="p-4">{row.item_count}</td><td className="p-4">{row.status}</td><td className="p-4"><Link className="text-brand-700" href={`/admin/requests/${row.id}`}>Details</Link></td></tr>)}</tbody></table>{rows.length === 0 && !error && <p className="p-6 text-muted">No requests found.</p>}{error && <p role="alert" className="p-6 text-red-700">{error}</p>}</div><div className="mt-4 flex gap-3"><button disabled={page === 0} onClick={() => setPage((value) => value - 1)} className="rounded-lg border border-line px-4 py-2 disabled:opacity-50">Previous</button><span className="py-2">Page {page + 1}</span><button disabled={rows.length < 20} onClick={() => setPage((value) => value + 1)} className="rounded-lg border border-line px-4 py-2 disabled:opacity-50">Next</button></div></main>;
}
