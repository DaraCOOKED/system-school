"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";
import { pickupValidationMessage } from "@/lib/pickup-time";

function phnomPenhInput(value: Date) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Phnom_Penh", year: "numeric", month: "2-digit", day: "2-digit",
    hour: "2-digit", minute: "2-digit", hourCycle: "h23",
  }).formatToParts(value).reduce<Record<string, string>>((result, part) => {
    if (part.type !== "literal") result[part.type] = part.value;
    return result;
  }, {});
  return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`;
}

const defaultDelayReason = "The requested materials are currently insufficient. Please wait until additional stock becomes available. We will notify you when your request is ready.";
type Item = { id: number; material_name: string; unit: string; quantity: number; current_stock: number; shortage: number };
type Detail = { id: number; status: string; pickup_at: string | null; requester_name: string; requester_email: string; you_are: string; section: string; other_remarks: string | null; rejection_reason: string | null; delay_reason: string | null; delayed_at: string | null; delayed_by_name: string | null; expected_availability: string | null; created_at: string; items: Item[]; email: { status: string }[] };
type Decision = "approve" | "delay" | "reject";

export default function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [request, setRequest] = useState<Detail | null>(null);
  const [dialog, setDialog] = useState<Decision | null>(null);
  const [pickupAt, setPickupAt] = useState("");
  const [delayReason, setDelayReason] = useState(defaultDelayReason);
  const [expectedAvailability, setExpectedAvailability] = useState("");
  const [rejectionReason, setRejectionReason] = useState("");
  const [now, setNow] = useState(() => Date.now());
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  function refresh() { http<Detail>(`/admin/material-requests/${id}`).then(setRequest).catch(() => setError("Request could not be loaded.")); }
  useEffect(() => { refresh(); }, [id]);
  useEffect(() => {
    if (dialog !== "approve") return;
    setNow(Date.now());
    const timer = window.setInterval(() => setNow(Date.now()), 30_000);
    return () => window.clearInterval(timer);
  }, [dialog]);

  if (!request) return <main role="status">{error || "Loading request…"}</main>;
  const short = request.items.some((item) => item.shortage > 0);
  const approvalMessage = short
    ? "Approval is unavailable because one or more materials have insufficient stock. Restock them or delay the request."
    : pickupValidationMessage(pickupAt, now);
  const delayMessage = delayReason.trim().length < 5 || delayReason.trim().length > 500
    ? "Enter a delay reason between 5 and 500 characters."
    : expectedAvailability && expectedAvailability < phnomPenhInput(new Date(now)).slice(0, 10)
      ? "Expected availability cannot be in the past." : null;
  const rejectMessage = rejectionReason.trim().length < 5 || rejectionReason.trim().length > 500
    ? "Enter a rejection reason between 5 and 500 characters." : null;
  const validationMessage = dialog === "approve" ? approvalMessage : dialog === "delay" ? delayMessage : rejectMessage;

  async function decide() {
    if (!dialog || validationMessage || busy) return;
    setBusy(true); setError(""); setSuccess("");
    const body = dialog === "approve" ? { pickupAt }
      : dialog === "delay" ? { reason: delayReason.trim(), expectedAvailability: expectedAvailability || null }
      : { reason: rejectionReason.trim() };
    try {
      await http<void>(`/admin/material-requests/${id}/${dialog}`, { method: "POST", body: JSON.stringify(body) });
      setSuccess(dialog === "delay" ? "Request delayed. The requester notification has been queued." : `Request ${dialog === "approve" ? "approved" : "rejected"}.`);
      setDialog(null);
      refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Decision failed."); }
    finally { setBusy(false); }
  }
  function openDialog(next: Decision) { setError(""); setSuccess(""); setDialog(next); }

  return <main>
    <Link href="/admin/requests" className="mb-5 inline-flex items-center gap-2 text-sm font-bold text-brand-700"><ArrowLeft size={16} />Back to requests</Link>
    <PageHeading title={`Request #${request.id}`} description={`Submitted ${formatDate(request.created_at)}`} action={<StatusBadge status={request.status} />} />
    <div className="grid gap-5 xl:grid-cols-2">
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requester information</h2><dl className="mt-5 grid gap-x-5 gap-y-4 sm:grid-cols-2">{[["Name", request.requester_name], ["Email", request.requester_email], ["Position / Subject taught", request.you_are], ["Section / Department", request.section], ["Other remarks; if you have.", request.other_remarks || "—"]].map(([label, value]) => <div key={label}><dt className="text-xs font-bold text-muted">{label}</dt><dd className="mt-1 break-words font-medium">{value}</dd></div>)}</dl></section>
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requested materials</h2><div className="mt-5 overflow-x-auto"><table className="data-table min-w-[560px]"><thead><tr><th>Material</th><th>Quantity</th><th>Current stock</th><th>Shortage</th></tr></thead><tbody>{request.items.map((item) => <tr key={item.id}><td className="font-semibold">{item.material_name}</td><td>{item.quantity} {item.unit}</td><td>{item.current_stock} {item.unit}</td><td className={item.shortage ? "font-bold text-red-700" : "font-semibold text-emerald-700"}>{item.shortage ? `${item.shortage} ${item.unit}` : "Sufficient"}</td></tr>)}</tbody></table></div>
        {short && <p role="alert" className="mt-4 rounded-lg bg-orange-50 p-3 text-sm font-semibold text-amber-900">Inventory is insufficient for this request. Approval is unavailable until all materials are restocked.</p>}
        {request.delay_reason && <p className="mt-5 rounded-lg bg-orange-50 p-3 text-sm text-amber-900"><strong>Delay reason:</strong> {request.delay_reason}<br /><strong>Delayed:</strong> {formatDate(request.delayed_at)}{request.delayed_by_name ? ` by ${request.delayed_by_name}` : ""}{request.expected_availability && <><br /><strong>Expected availability:</strong> {String(request.expected_availability).slice(0, 10)}</>}</p>}
        {request.rejection_reason && <p className="mt-5 rounded-lg bg-red-50 p-3 text-sm text-red-800"><strong>Rejection reason:</strong> {request.rejection_reason}</p>}
        <p className="mt-5 text-sm text-muted">Notification: {request.email[0]?.status ?? "No decision yet"}</p>
        {request.pickup_at && <p className="mt-3 rounded-lg bg-brand-50 p-3 text-sm text-brand-900"><strong>Pickup scheduled</strong><br />{formatDate(request.pickup_at)} · Phnom Penh time</p>}
      </section>
    </div>
    {(request.status === "PENDING" || request.status === "DELAYED") && <section className="panel panel-pad mt-5"><h2 className="text-lg font-bold text-brand-900">Decision</h2>{short && <p className="mt-2 text-sm font-semibold text-red-700">Restock the short materials before approval. You can delay or reject this request now.</p>}<div className="mt-4 flex flex-wrap gap-3"><button disabled={short || busy} onClick={() => openDialog("approve")} className="btn btn-primary">Approve request</button>{request.status === "PENDING" && <button disabled={busy} onClick={() => openDialog("delay")} className="btn bg-orange-50 text-amber-900 hover:bg-orange-100">Delay request</button>}<button disabled={busy} onClick={() => openDialog("reject")} className="btn btn-danger">Reject request</button></div></section>}
    {success && <p role="status" className="mt-4 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}
    {error && !dialog && <p role="alert" className="mt-4 text-red-700">{error}</p>}
    {dialog && <div className="fixed inset-0 z-50 grid place-items-center bg-[#012b40]/65 p-4"><section role="dialog" aria-modal="true" aria-labelledby="decision-title" className="panel w-full max-w-md p-6">
      <h2 id="decision-title" className="text-xl font-bold text-brand-900">{dialog === "approve" ? "Approve request?" : dialog === "delay" ? "Delay request?" : "Reject request?"}</h2>
      <p className="mt-2 text-sm text-muted">{dialog === "approve" ? "Approval will deduct the requested quantities from stock." : dialog === "delay" ? "This request will remain active until the required materials become available. The requester will receive a notification." : "The requester will receive your rejection reason."}</p>
      {dialog === "approve" && <label className="mt-5 block text-sm font-bold">Pickup date and time (Phnom Penh) <span className="text-red-700">*</span><input type="datetime-local" className="field mt-2" required value={pickupAt} min={phnomPenhInput(new Date(now + 60_000))} onChange={(event) => { setPickupAt(event.target.value); setError(""); }} /></label>}
      {dialog === "delay" && <><label className="mt-5 block text-sm font-bold">Reason for delay <span className="text-red-700">*</span><textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} required value={delayReason} onChange={(event) => { setDelayReason(event.target.value); setError(""); }} /></label><label className="mt-4 block text-sm font-bold">Expected availability date (optional)<input type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={expectedAvailability} onChange={(event) => { setExpectedAvailability(event.target.value); setError(""); }} /></label></>}
      {dialog === "reject" && <label className="mt-5 block text-sm font-bold">Reason<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} required value={rejectionReason} onChange={(event) => { setRejectionReason(event.target.value); setError(""); }} /></label>}
      {validationMessage && <p role="alert" className="mt-3 text-sm text-red-700">{validationMessage}</p>}{error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      <div className="mt-6 flex flex-wrap justify-end gap-3"><button className="btn btn-secondary" disabled={busy} onClick={() => setDialog(null)}>Cancel</button><button disabled={busy || !!validationMessage} className={`btn ${dialog === "approve" ? "btn-primary" : dialog === "delay" ? "bg-orange-50 text-amber-900 hover:bg-orange-100" : "btn-danger"}`} onClick={decide}>{busy ? "Saving…" : `Confirm ${dialog}`}</button></div>
    </section></div>}
  </main>;
}
