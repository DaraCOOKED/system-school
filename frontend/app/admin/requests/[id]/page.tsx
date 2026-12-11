"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";
import { pickupValidationMessage } from "@/lib/pickup-time";

function localDateTimeInput(value: Date) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Phnom_Penh", year: "numeric", month: "2-digit", day: "2-digit",
    hour: "2-digit", minute: "2-digit", hourCycle: "h23",
  }).formatToParts(value).reduce<Record<string, string>>((result, part) => {
    if (part.type !== "literal") result[part.type] = part.value;
    return result;
  }, {});
  return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`;
}

type Item = { id: number; material_name: string; unit: string; quantity: number; current_stock: number };
type Detail = { id: number; status: string; pickup_at: string | null; requester_name: string; requester_email: string; you_are: string; section: string; other_remarks: string | null; rejection_reason: string | null; created_at: string; items: Item[]; email: { status: string }[] };
export default function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [request, setRequest] = useState<Detail | null>(null);
  const [reason, setReason] = useState("");
  const [pickupAt, setPickupAt] = useState("");
  const [now, setNow] = useState(() => Date.now());
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [dialog, setDialog] = useState<"approve" | "reject" | null>(null);
  function refresh() { http<Detail>(`/admin/material-requests/${id}`).then(setRequest).catch(() => setError("Request could not be loaded.")); }
  useEffect(() => { refresh(); }, [id]);
  useEffect(() => {
    if (dialog !== "approve") return;
    setNow(Date.now());
    const timer = window.setInterval(() => setNow(Date.now()), 30_000);
    return () => window.clearInterval(timer);
  }, [dialog]);
  async function decide() {
    if (!dialog) return;
    if (dialog === "approve" && (short || pickupValidationMessage(pickupAt))) return;
    setBusy(true); setError("");
    try { await http<void>(`/admin/material-requests/${id}/${dialog}`, { method: "POST", body: dialog === "reject" ? JSON.stringify({ reason }) : JSON.stringify({ pickupAt }) }); setDialog(null); refresh(); }
    catch (failure) { setError(failure instanceof Error ? failure.message : "Decision failed."); }
    finally { setBusy(false); }
  }
  if (!request) return <main role="status">{error || "Loading request…"}</main>;
  const short = request.items.some((item) => item.current_stock < item.quantity);
  const approvalMessage = short
    ? "Approval is unavailable because a requested material has insufficient stock."
    : pickupValidationMessage(pickupAt, now);
  return <main><Link href="/admin/requests" className="mb-5 inline-flex items-center gap-2 text-sm font-bold text-brand-700"><ArrowLeft size={16} />Back to requests</Link><PageHeading title={`Request #${request.id}`} description={`Submitted ${formatDate(request.created_at)}`} action={<StatusBadge status={request.status} />} /><div className="grid gap-5 xl:grid-cols-2"><section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requester information</h2><dl className="mt-5 grid gap-x-5 gap-y-4 sm:grid-cols-2">{[["Name", request.requester_name], ["Email", request.requester_email], ["Position / Subject taught", request.you_are], ["Section / Department", request.section], ["Other remarks; if you have.", request.other_remarks || "—"]].map(([label, value]) => <div key={label}><dt className="text-xs font-bold text-muted">{label}</dt><dd className="mt-1 break-words font-medium">{value}</dd></div>)}</dl></section><section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requested materials</h2><div className="mt-5 overflow-x-auto"><table className="data-table min-w-[450px]"><thead><tr><th>Material</th><th>Quantity</th><th>Current stock</th></tr></thead><tbody>{request.items.map((item) => <tr key={item.id}><td className="font-semibold">{item.material_name}</td><td>{item.quantity} {item.unit}</td><td className={item.current_stock < item.quantity ? "font-bold text-red-700" : "text-emerald-700"}>{item.current_stock} {item.unit}</td></tr>)}</tbody></table></div>{request.rejection_reason && <p className="mt-5 rounded-lg bg-red-50 p-3 text-sm text-red-800"><strong>Rejection reason:</strong> {request.rejection_reason}</p>}<p className="mt-5 text-sm text-muted">Notification: {request.email[0]?.status ?? "No decision yet"}</p>{request.pickup_at && <p className="mt-3 rounded-lg bg-brand-50 p-3 text-sm text-brand-900"><strong>Pickup scheduled</strong><br />{formatDate(request.pickup_at)} · Phnom Penh time</p>}</section></div>{request.status === "PENDING" && <div className="panel panel-pad mt-5"><h2 className="text-lg font-bold text-brand-900">Decision</h2>{short && <p className="mt-2 text-sm font-semibold text-red-700">Restock the short materials before approval.</p>}<div className="mt-4 flex flex-wrap gap-3"><button disabled={short || busy} onClick={() => { setError(""); setDialog("approve"); }} className="btn btn-primary">Approve request</button><button disabled={busy} onClick={() => setDialog("reject")} className="btn btn-danger">Reject request</button></div></div>}{error && <p role="alert" className="mt-4 text-red-700">{error}</p>}{dialog && <div className="fixed inset-0 z-50 grid place-items-center bg-[#012b40]/65 p-4"><section role="dialog" aria-modal="true" aria-labelledby="decision-title" className="panel w-full max-w-md p-6"><h2 id="decision-title" className="text-xl font-bold text-brand-900">{dialog === "approve" ? "Approve request?" : "Reject request?"}</h2><p className="mt-2 text-sm text-muted">{dialog === "approve" ? "Approval will deduct the requested quantities from stock." : "The requester will receive your rejection reason."}</p>{dialog === "approve" && <label className="mt-5 block text-sm font-bold">Pickup date and time (Phnom Penh) <span className="text-red-700">*</span><input type="datetime-local" className="field mt-2" required value={pickupAt} min={localDateTimeInput(new Date(now + 60_000))} onChange={(event) => { setPickupAt(event.target.value); setError(""); }} /></label>}{dialog === "approve" && approvalMessage && <p role="alert" className="mt-3 text-sm text-red-700">{approvalMessage}</p>}{error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}{dialog === "reject" && <label className="mt-5 block text-sm font-bold">Reason<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} required value={reason} onChange={(event) => setReason(event.target.value)} /></label>}<div className="mt-6 flex flex-wrap justify-end gap-3"><button className="btn btn-secondary" onClick={() => setDialog(null)}>Cancel</button><button disabled={busy || (dialog === "reject" && (reason.trim().length < 5 || reason.trim().length > 500)) || (dialog === "approve" && approvalMessage !== null)} className={`btn ${dialog === "approve" ? "btn-primary" : "btn-danger"}`} onClick={decide}>{busy ? "Saving…" : `Confirm ${dialog}`}</button></div></section></div>}</main>;
}
