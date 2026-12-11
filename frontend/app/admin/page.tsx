"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { http } from "@/lib/http";

type RequestRow = { id: number; status: string; requester_name: string; created_at: string; item_count: number };

export default function AdminPage() {
  const [requests, setRequests] = useState<RequestRow[]>([]);
  const [summary, setSummary] = useState<{ pending: number; approved: number; rejected: number; lowStock: number } | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    http<RequestRow[]>("/admin/material-requests?status=PENDING&size=5")
      .then(setRequests).catch(() => setError("Requests could not be loaded."));
    http<{ pending: number; approved: number; rejected: number; lowStock: number }>("/admin/dashboard/summary")
      .then(setSummary).catch(() => setError("Summary could not be loaded."));
  }, []);
  return <main><h1 className="text-3xl font-semibold text-brand-900">Dashboard</h1><div className="mt-7 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{summary && ([ ["Pending", summary.pending], ["Approved", summary.approved], ["Rejected", summary.rejected], ["Low stock", summary.lowStock] ] as const).map(([label, value]) => <div key={label} className="rounded-xl border border-line bg-white p-5"><p className="text-sm text-muted">{label}</p><p className="mt-2 text-3xl font-semibold text-brand-900">{value}</p></div>)}</div><div className="mt-8 rounded-xl border border-line bg-white p-6"><div className="flex items-center justify-between"><h2 className="text-lg font-semibold">Newest pending requests</h2><Link href="/admin/requests" className="text-sm font-medium text-brand-700">View all</Link></div>{error && <p role="alert" className="mt-4 text-red-700">{error}</p>}{requests.length === 0 && !error && <p className="mt-4 text-muted">No pending requests.</p>}<ul className="mt-4 divide-y divide-line">{requests.map((request) => <li key={request.id} className="flex flex-wrap items-center justify-between gap-3 py-3"><span>{request.requester_name} · {request.item_count} items</span><Link className="font-medium text-brand-700" href={`/admin/requests/${request.id}`}>View request</Link></li>)}</ul></div></main>;
}
