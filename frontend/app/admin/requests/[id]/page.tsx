"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { http } from "@/lib/http";

type Item = { id: number; material_name: string; unit: string; quantity: number; current_stock: number };
type Detail = { id: number; status: string; requester_name: string; requester_email: string; you_are: string; student_class: string | null; section: string; other_remarks: string | null; rejection_reason: string | null; items: Item[]; email: { status: string }[] };

export default function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [request, setRequest] = useState<Detail | null>(null);
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  function refresh() { http<Detail>(`/admin/material-requests/${id}`).then(setRequest).catch(() => setError("Request could not be loaded.")); }
  useEffect(() => { refresh(); }, [id]);
  async function decide(action: "approve" | "reject") {
    if (!window.confirm(`Are you sure you want to ${action} this request?`)) return;
    setBusy(true); setError("");
    try { await http<void>(`/admin/material-requests/${id}/${action}`, { method: "POST", body: action === "reject" ? JSON.stringify({ reason }) : undefined }); refresh(); }
    catch (failure) { setError(failure instanceof Error ? failure.message : "Decision failed."); }
    finally { setBusy(false); }
  }
  if (!request) return <main role="status">{error || "Loading request…"}</main>;
  const short = request.items.some((item) => item.current_stock < item.quantity);
  return <main><h1 className="text-3xl font-semibold text-brand-900">Request #{request.id}</h1><p className="mt-2 text-muted">{request.status}</p><div className="mt-7 grid gap-5 lg:grid-cols-2"><section className="rounded-xl border border-line bg-white p-6"><h2 className="text-lg font-semibold">Requester and answers</h2><dl className="mt-4 space-y-3"><div><dt className="text-sm text-muted">Name</dt><dd>{request.requester_name}</dd></div><div><dt className="text-sm text-muted">Email</dt><dd>{request.requester_email}</dd></div><div><dt className="text-sm text-muted">You are:</dt><dd>{request.you_are}</dd></div><div><dt className="text-sm text-muted">Class</dt><dd>{request.student_class || "—"}</dd></div><div><dt className="text-sm text-muted">Section</dt><dd>{request.section}</dd></div><div><dt className="text-sm text-muted">Remarks</dt><dd>{request.other_remarks || "—"}</dd></div></dl></section><section className="rounded-xl border border-line bg-white p-6"><h2 className="text-lg font-semibold">Materials</h2><ul className="mt-4 divide-y divide-line">{request.items.map((item) => <li key={item.id} className="flex justify-between gap-4 py-3"><span>{item.material_name} · {item.quantity} {item.unit}</span><span className={item.current_stock < item.quantity ? "text-red-700" : "text-emerald-700"}>{item.current_stock} in stock</span></li>)}</ul><p className="mt-5 text-sm text-muted">Email status {request.email[0]?.status ?? "No decision yet"}</p>{request.rejection_reason && <p className="mt-3">Reason {request.rejection_reason}</p>}</section></div>{request.status === "PENDING" && <section className="mt-6 rounded-xl border border-line bg-white p-6"><h2 className="text-lg font-semibold">Decision</h2><div className="mt-4 flex flex-wrap gap-3"><button disabled={short || busy} title={short ? "Insufficient stock" : undefined} onClick={() => decide("approve")} className="min-h-11 rounded-lg bg-brand-600 px-5 text-white disabled:opacity-50">Approve</button><input aria-label="Rejection reason" value={reason} onChange={(event) => setReason(event.target.value)} minLength={5} maxLength={500} placeholder="Rejection reason" className="min-h-11 flex-1 rounded-lg border border-line px-3" /><button disabled={reason.trim().length < 5 || busy} onClick={() => decide("reject")} className="min-h-11 rounded-lg border border-red-700 px-5 text-red-700 disabled:opacity-50">Reject</button></div>{short && <p className="mt-3 text-sm text-red-700">Restock the short materials before approval.</p>}</section>}{error && <p role="alert" className="mt-4 text-red-700">{error}</p>}</main>;
}
