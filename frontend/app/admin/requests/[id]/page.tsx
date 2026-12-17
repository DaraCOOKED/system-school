"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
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

type Notice = { id: number; notification_type: string; status: string; last_error: string | null; provider_message_id: string | null; sent_at: string | null };
const notificationLabel: Record<string, string> = { PENDING: "Not sent", SENDING: "Sending", SENT: "Sent to provider", FAILED: "Failed" };
type Item = { id: number; material_name: string; unit: string; quantity: number; current_stock: number; shortage: number };
type Detail = { id: number; status: string; pickup_at: string | null; approval_instructions: string | null; requester_name: string; requester_email: string; you_are: string; section: string; other_remarks: string | null; rejection_reason: string | null; delay_reason: string | null; delayed_at: string | null; delayed_by_name: string | null; expected_availability: string | null; created_at: string; items: Item[]; email: Notice[] };
type Decision = "approve" | "delay" | "reject";

export default function RequestDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [request, setRequest] = useState<Detail | null>(null);
  const [dialog, setDialog] = useState<Decision | null>(null);
  const [pickupAt, setPickupAt] = useState("");
  const [instructions, setInstructions] = useState("");
  const modal = useRef<HTMLDialogElement>(null);
  const submitting = useRef(false);
  const [emailSettings, setEmailSettings] = useState<{ mode: string; testMode: boolean; testRecipient: string } | null>(null);
  const [delayReason, setDelayReason] = useState("");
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

  useEffect(() => {
    http<{ mode: string; testMode: boolean; testRecipient: string }>("/admin/material-requests/email-settings").then(setEmailSettings).catch(() => setError("Email settings could not be loaded."));
  }, []);
  useEffect(() => {
    if (dialog) modal.current?.showModal();
    else modal.current?.close();
  }, [dialog]);
  useEffect(() => {
    if (emailSettings?.mode === "LOG" || !request?.email.some(n => n.status === "PENDING" || n.status === "SENDING")) return;
    const timer = window.setInterval(refresh, 3000);
    return () => window.clearInterval(timer);
  }, [request, emailSettings]);

  async function retry(notificationId: number) {
    if (submitting.current) return;
    submitting.current = true; setBusy(true); setError("");
    try {
      await http<void>(`/admin/material-requests/${id}/notifications/${notificationId}/retry`, { method: "POST" });
      refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Email retry failed."); }
    finally { submitting.current = false; setBusy(false); }
  }

  if (!request) return <main role="status">{error || "Loading request…"}</main>;
  const short = request.items.some((item) => item.shortage > 0);
  const approvalMessage = short
    ? "Approval is unavailable because one or more materials have insufficient stock. Restock them or delay the request."
    : pickupValidationMessage(pickupAt, now);
  const delayMessage = delayReason.trim().length < 5 || delayReason.trim().length > 500
    ? "Enter a delay reason between 5 and 500 characters."
    : !expectedAvailability ? "Enter the expected material availability date."
    : expectedAvailability < phnomPenhInput(new Date(now)).slice(0, 10)
      ? "Expected availability cannot be in the past." : null;
  const rejectMessage = rejectionReason.trim().length < 5 || rejectionReason.trim().length > 500
    ? "Enter a rejection reason between 5 and 500 characters." : null;
  const validationMessage = dialog === "approve" ? approvalMessage : dialog === "delay" ? delayMessage : rejectMessage;

  async function decide() {
    if (!dialog || validationMessage || submitting.current) return;
    submitting.current = true;
    setBusy(true); setError(""); setSuccess("");
    const body = dialog === "approve" ? { pickupAt, instructions: instructions.trim() || null }
      : dialog === "delay" ? { reason: delayReason.trim(), expectedAvailability: expectedAvailability || null }
      : { reason: rejectionReason.trim() };
    try {
      await http<void>(`/admin/material-requests/${id}/${dialog}`, { method: "POST", body: JSON.stringify(body) });
      setSuccess(`Request ${dialog === "approve" ? "approved" : dialog === "delay" ? "delayed" : "rejected"}. Decision saved; check the email status below for provider confirmation.`);
      setDialog(null);
      refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Decision failed."); }
    finally { submitting.current = false; setBusy(false); }
  }
  function openDialog(next: Decision) { setError(""); setSuccess(""); setDialog(next); }

  return <main>
    <Link href="/admin/requests" className="mb-5 inline-flex items-center gap-2 text-sm font-bold text-brand-700"><ArrowLeft size={16} />Back to requests</Link>
    <PageHeading title={`Request #${request.id}`} description={`Submitted ${formatDate(request.created_at)}`} action={<StatusBadge status={request.status} />} />
    {emailSettings && <p role="status" className="mb-5 rounded-lg bg-brand-50 p-3 text-sm text-brand-900">{emailSettings.mode === "LOG" ? "Email mode: LOG. No emails will be sent." : emailSettings.testMode ? `${emailSettings.mode} test mode: notifications go only to ${emailSettings.testRecipient} with a [TEST] subject. Requester emails remain saved.` : `${emailSettings.mode} email: notifications go to the requester.`}</p>}
    <div className="grid gap-5">
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requester information</h2><dl className="mt-5 grid gap-x-5 gap-y-4 sm:grid-cols-2 xl:grid-cols-4">{[["Name", request.requester_name], ["Email", request.requester_email], ["Role / position", request.you_are], ["Section / Department", request.section], ["Other remarks; if you have.", request.other_remarks || "—"]].map(([label, value]) => <div key={label}><dt className="text-xs font-bold text-muted">{label}</dt><dd className="mt-1 break-words font-medium">{value}</dd></div>)}</dl></section>
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requested materials</h2><div className="mt-5 overflow-x-auto"><table className="data-table min-w-[680px]"><thead><tr><th>Material</th><th>Requested qty</th><th>Current stock</th><th>Unit</th><th>Availability</th></tr></thead><tbody>{request.items.map((item) => <tr key={item.id}><td className="font-semibold">{item.material_name}</td><td>{item.quantity}</td><td>{item.current_stock}</td><td>{item.unit}</td><td><span className={`rounded-full px-3 py-1 text-xs font-bold ${item.shortage ? "bg-red-50 text-red-700" : "bg-emerald-50 text-emerald-700"}`}>{item.shortage ? `Short by ${item.shortage}` : "Available"}</span></td></tr>)}</tbody></table></div>
        {short && <p role="alert" className="mt-4 rounded-lg bg-orange-50 p-3 text-sm font-semibold text-amber-900">Inventory is insufficient for this request. Approval is unavailable until all materials are restocked.</p>}
        {request.delay_reason && <p className="mt-5 rounded-lg bg-orange-50 p-3 text-sm text-amber-900"><strong>Delay reason:</strong> {request.delay_reason}<br /><strong>Delayed:</strong> {formatDate(request.delayed_at)}{request.delayed_by_name ? ` by ${request.delayed_by_name}` : ""}{request.expected_availability && <><br /><strong>Expected availability:</strong> {String(request.expected_availability).slice(0, 10)}</>}</p>}
        {request.rejection_reason && <p className="mt-5 rounded-lg bg-red-50 p-3 text-sm text-red-800"><strong>Rejection reason:</strong> {request.rejection_reason}</p>}
        <div className="mt-5 space-y-3"><h3 className="font-bold">Email notifications</h3>{request.email.length === 0 && <p className="text-sm text-muted">Not sent — no decision yet</p>}{request.email.map(notice => <div key={notice.id} className="rounded-lg border border-line p-3 text-sm"><p><strong>{notice.notification_type}</strong>: {notice.status === "SENT" && !notice.provider_message_id ? "Provider confirmation unavailable (legacy)" : notificationLabel[notice.status] ?? notice.status}</p>{notice.sent_at && <p>{formatDate(notice.sent_at)}</p>}{notice.provider_message_id && <p className="break-all text-muted">Provider ID: {notice.provider_message_id}</p>}{notice.last_error && <p role="alert" className="mt-2 text-red-700">{notice.last_error}</p>}{notice.status !== "SENT" && emailSettings?.mode !== "LOG" && <button className="btn btn-secondary mt-2" disabled={busy} onClick={() => retry(notice.id)}>{busy ? "Processing…" : notice.status === "FAILED" ? "Retry email" : "Check / retry email"}</button>}</div>)}</div>
        {request.approval_instructions && <p className="mt-3 text-sm"><strong>Additional instructions:</strong> {request.approval_instructions}</p>}
        {request.pickup_at && <p className="mt-3 rounded-lg bg-brand-50 p-3 text-sm text-brand-900"><strong>Pickup scheduled</strong><br />{formatDate(request.pickup_at)} · Phnom Penh time</p>}
      </section>
    </div>
    {(request.status === "PENDING" || request.status === "DELAYED") && <section className="panel panel-pad mt-5"><h2 className="text-lg font-bold text-brand-900">Decision</h2>{short && <p className="mt-2 text-sm font-semibold text-red-700">Restock the short materials before approval. You can delay or reject this request now.</p>}<div className="mt-4 flex flex-wrap gap-3"><button disabled={busy} onClick={() => openDialog("approve")} className="btn btn-primary">Approve request</button>{request.status === "PENDING" && <button disabled={busy} onClick={() => openDialog("delay")} className="btn bg-orange-50 text-amber-900 hover:bg-orange-100">Delay request</button>}<button disabled={busy} onClick={() => openDialog("reject")} className="btn btn-danger">Reject request</button></div></section>}
    {success && <p role="status" className="mt-4 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}
    {error && !dialog && <p role="alert" className="mt-4 text-red-700">{error}</p>}
    <dialog ref={modal} aria-labelledby="decision-title" onCancel={event => { if (busy) event.preventDefault(); else setDialog(null); }} className="panel fixed inset-0 m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-md overflow-y-auto p-6 backdrop:bg-[#012b40]/65">{dialog && <>
      <h2 id="decision-title" className="text-xl font-bold text-brand-900">{dialog === "approve" ? "Approve request?" : dialog === "delay" ? "Delay request?" : "Reject request?"}</h2>
      <p className="mt-2 text-sm text-muted">{dialog === "approve" ? "Approval will deduct the requested quantities from stock." : dialog === "delay" ? "This request will remain active until the required materials become available. The requester will receive a notification." : "The requester will receive your rejection reason."}</p>
      <p className="mt-3 text-sm font-semibold">Request #{request.id} · {request.requester_name}</p><ul className="mt-2 text-sm">{request.items.map(item => <li key={item.id}>{item.material_name}: {item.quantity} {item.unit}</li>)}</ul>
      <p className="mt-3 text-sm text-brand-900">An automatic email will be queued after this decision is saved.{emailSettings?.testMode ? ` Test recipient: ${emailSettings.testRecipient}.` : ""}</p>
      {dialog === "approve" && <><label className="mt-5 block text-sm font-bold">Pickup date and time (Phnom Penh) <span className="text-red-700">*</span><input aria-label="Pickup date (required)" type="date" className="field mt-2" required value={pickupAt.split("T")[0] || ""} min={phnomPenhInput(new Date(now)).slice(0, 10)} onChange={event => { setPickupAt(`${event.target.value}T${pickupAt.split("T")[1] || ""}`); setError(""); }} /><input aria-label="Pickup time (required)" type="time" className="field mt-2" required value={pickupAt.split("T")[1] || ""} onChange={event => { setPickupAt(`${pickupAt.split("T")[0] || ""}T${event.target.value}`); setError(""); }} /></label><label className="mt-4 block text-sm font-bold">Additional instructions (optional)<textarea className="field mt-2" maxLength={2000} value={instructions} onChange={event => setInstructions(event.target.value)} /></label></>}
      {dialog === "delay" && <><label className="mt-5 block text-sm font-bold">Reason for delay <span className="text-red-700">*</span><textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} required value={delayReason} onChange={(event) => { setDelayReason(event.target.value); setError(""); }} /></label><label className="mt-4 block text-sm font-bold">Expected material availability date *<input required type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={expectedAvailability} onChange={(event) => { setExpectedAvailability(event.target.value); setError(""); }} /></label></>}
      {dialog === "reject" && <label className="mt-5 block text-sm font-bold">Rejection reason *<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} required value={rejectionReason} onChange={(event) => { setRejectionReason(event.target.value); setError(""); }} /></label>}
      {validationMessage && <p role="alert" className="mt-3 text-sm text-red-700">{validationMessage}</p>}{error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      <div className="mt-6 flex flex-wrap justify-end gap-3"><button className="btn btn-secondary" disabled={busy} onClick={() => setDialog(null)}>Cancel</button><button disabled={busy || !!validationMessage} className={`btn ${dialog === "approve" ? "btn-primary" : dialog === "delay" ? "bg-orange-50 text-amber-900 hover:bg-orange-100" : "btn-danger"}`} onClick={decide}>{busy ? "Saving…" : `Confirm ${dialog}`}</button></div>
    </>}</dialog>
  </main>;
}
