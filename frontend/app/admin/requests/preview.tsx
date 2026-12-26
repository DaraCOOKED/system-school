"use client";

import Link from "next/link";
import { createPortal } from "react-dom";
import { useEffect, useRef, useState } from "react";
import { formatDate, StatusBadge } from "@/components/common/ui";
import { phnomPenhInput, pickupValidationMessage } from "@/lib/pickup-time";
import { http } from "@/lib/http";
import { allowedMaterialActions, type MaterialDecision } from "@/lib/request-decisions";

type Item = { id: number; material_name: string; unit: string; quantity: number; current_stock: number; shortage: number };
type Detail = {
  id: number; status: string; requester_name: string; requester_email: string;
  items: Item[]; pickup_at: string | null; approval_instructions: string | null;
  delay_reason: string | null; expected_availability: string | null;
  rejection_reason: string | null; decided_at: string | null;
};
type Decision = MaterialDecision;

export function MaterialRequestPreview({ id, anchor, onClose, onConfirmed, onHover, onLeave, onHold }:
  { id: number; anchor: { left: number; top: number; bottom: number }; onClose: () => void;
    onConfirmed: (message: string) => void; onHover: () => void; onLeave: () => void; onHold: (hold: boolean) => void }) {
  const [request, setRequest] = useState<Detail | null>(null);
  const [error, setError] = useState("");
  const [decision, setDecision] = useState<Decision | null>(null);
  const [pickupAt, setPickupAt] = useState("");
  const [instructions, setInstructions] = useState("");
  const [reason, setReason] = useState("");
  const [expectedAvailability, setExpectedAvailability] = useState("");
  const [now, setNow] = useState(() => Date.now());
  const [busy, setBusy] = useState(false);
  const [testRecipient, setTestRecipient] = useState("");
  const modal = useRef<HTMLDialogElement>(null);
  const submitting = useRef(false);

  useEffect(() => {
    let active = true;
    http<Detail>(`/admin/material-requests/${id}`)
      .then((value) => { if (active) setRequest(value); })
      .catch(() => { if (active) setError("Request preview could not be loaded."); });
    http<{ testMode: boolean; testRecipient: string }>("/admin/material-requests/email-settings")
      .then((settings) => { if (active && settings.testMode) setTestRecipient(settings.testRecipient); })
      .catch(() => {});
    return () => { active = false; };
  }, [id]);

  useEffect(() => {
    if (!decision) return;
    modal.current?.showModal();
    setNow(Date.now());
    const timer = window.setInterval(() => setNow(Date.now()), 30_000);
    return () => window.clearInterval(timer);
  }, [decision]);

  function closeDecision() { if (!busy) { setDecision(null); onHold(false); } }
  function openDecision(next: Decision) {
    setError(""); setReason(""); setPickupAt(""); setExpectedAvailability(""); setInstructions("");
    onHold(true); setDecision(next);
  }

  const shortage = request?.items.some((item) => item.shortage > 0) ?? false;
  const validation = decision === "approve"
    ? shortage ? "Approval is unavailable until all materials are in stock." : pickupValidationMessage(pickupAt, now)
    : decision === "delay"
      ? reason.trim().length < 5 || reason.trim().length > 500 ? "Enter a delay reason between 5 and 500 characters."
        : !expectedAvailability || expectedAvailability < phnomPenhInput(new Date(now)).slice(0, 10)
          ? "Choose an availability date today or later in Phnom Penh." : null
      : decision === "reject" && (reason.trim().length < 5 || reason.trim().length > 500)
        ? "Enter a rejection reason between 5 and 500 characters." : null;

  async function confirm() {
    if (!request || !decision || validation || submitting.current) return;
    submitting.current = true; setBusy(true); setError("");
    const body = decision === "approve" ? { pickupAt, instructions: instructions.trim() || null }
      : decision === "delay" ? { reason: reason.trim(), expectedAvailability }
      : { reason: reason.trim() };
    try {
      await http<void>(`/admin/material-requests/${id}/${decision}`, { method: "POST", body: JSON.stringify(body) });
      onHold(false);
      onConfirmed(`Request #${id} ${decision === "approve" ? "approved" : decision === "delay" ? "delayed" : "rejected"}. The notification was queued after the decision.`);
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Decision could not be saved.");
      http<Detail>(`/admin/material-requests/${id}`).then(setRequest).catch(() => {});
    } finally { submitting.current = false; setBusy(false); }
  }

  const left = Math.max(12, Math.min(anchor.left, window.innerWidth - 412));
  const top = Math.max(12, Math.min(anchor.bottom + 6, window.innerHeight - 480));
  return createPortal(<>
    <section aria-label={`Request #${id} preview`} className="fixed z-50 w-[min(400px,calc(100vw-24px))] max-h-[calc(100dvh-24px)] overflow-y-auto rounded-xl border border-line bg-white p-5 shadow-2xl"
      style={{ left, top }} onMouseEnter={onHover} onMouseLeave={onLeave}>
      <div className="flex items-start justify-between gap-3"><div><h2 className="text-lg font-bold text-brand-900">Request #{id}</h2>{request && <p className="text-sm text-muted">{request.requester_name}</p>}</div><button type="button" className="text-sm font-semibold text-brand-700" onClick={onClose}>Close</button></div>
      {!request && !error && <p role="status" className="mt-4 text-sm text-muted">Loading request…</p>}
      {request && <><div className="mt-4 flex items-center gap-2"><StatusBadge status={request.status} /><span className="text-xs text-muted">{request.items.length} materials</span></div>
        <ul className="mt-4 space-y-2 text-sm">{request.items.map((item) => <li key={item.id} className="flex justify-between gap-3 border-b border-line pb-2"><span>{item.material_name} · {item.quantity} {item.unit}</span><span className={item.shortage ? "font-semibold text-red-700" : "text-green-700"}>{item.shortage ? `Short ${item.shortage}` : "Available"}</span></li>)}</ul>
        {request.status === "DELAYED" && <p className="mt-3 rounded-lg bg-amber-50 p-3 text-sm text-amber-900"><strong>Delayed:</strong> {request.delay_reason}{request.expected_availability && <><br />Expected availability: {String(request.expected_availability).slice(0, 10)}</>}</p>}
        {request.status === "APPROVED" && <p className="mt-3 rounded-lg bg-green-50 p-3 text-sm text-green-900"><strong>Approved</strong>{request.decided_at && <> · {formatDate(request.decided_at)}</>}{request.pickup_at && <><br />Pickup {formatDate(request.pickup_at)}</>}{request.approval_instructions && <><br />{request.approval_instructions}</>}</p>}
        {request.status === "REJECTED" && <p className="mt-3 rounded-lg bg-red-50 p-3 text-sm text-red-800"><strong>Rejected</strong>{request.decided_at && <> · {formatDate(request.decided_at)}</>}<br />{request.rejection_reason || "No reason recorded"}</p>}
        {allowedMaterialActions(request.status).length > 0 && <div className="mt-4 flex flex-wrap gap-2"><button className="btn btn-primary text-sm" disabled={busy || shortage} title={shortage ? "Restock short materials before approval" : undefined} onClick={() => openDecision("approve")}>Approve</button>{request.status === "PENDING" && <button className="btn bg-orange-50 text-sm text-amber-900 hover:bg-orange-100" disabled={busy} onClick={() => openDecision("delay")}>Delay</button>}<button className="btn btn-danger text-sm" disabled={busy} onClick={() => openDecision("reject")}>Reject</button></div>}
        {shortage && allowedMaterialActions(request.status).length > 0 && <p className="mt-2 text-xs text-red-700">Approval needs sufficient stock; delay or reject is still available.</p>}
        <Link href={`/admin/requests/${id}`} className="mt-4 inline-block text-sm font-semibold text-brand-700">Full request details →</Link>
      </>}
      {error && !decision && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
    </section>
    {decision && request && <dialog ref={modal} aria-labelledby="hover-decision-title" onCancel={(event) => { if (busy) event.preventDefault(); else closeDecision(); }} className="panel fixed inset-0 m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-md overflow-y-auto p-6 backdrop:bg-[#012b40]/65">
      <h2 id="hover-decision-title" className="text-xl font-bold text-brand-900">{decision === "approve" ? "Approve" : decision === "delay" ? "Delay" : "Reject"} request #{id}?</h2>
      <p className="mt-2 text-sm text-muted">{decision === "approve" ? "Approval deducts stock and schedules pickup." : decision === "delay" ? "The request stays open for a later decision." : "The rejection is final."}</p>
      <p className="mt-3 text-sm">{request.requester_name} · {request.items.map((item) => `${item.material_name}: ${item.quantity} ${item.unit}`).join(", ")}</p>
      <p className="mt-3 text-sm text-brand-900">An email is queued after the decision is saved.{testRecipient ? ` Test recipient: ${testRecipient}.` : ""}</p>
      {decision === "approve" && <><label className="mt-5 block text-sm font-bold">Pickup date and time (Phnom Penh) *<input type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={pickupAt.split("T")[0] || ""} onChange={(event) => setPickupAt(`${event.target.value}T${pickupAt.split("T")[1] || ""}`)} /><input type="time" className="field mt-2" value={pickupAt.split("T")[1] || ""} onChange={(event) => setPickupAt(`${pickupAt.split("T")[0] || ""}T${event.target.value}`)} /></label><label className="mt-4 block text-sm font-bold">Additional instructions (optional)<textarea className="field mt-2" maxLength={2000} value={instructions} onChange={(event) => setInstructions(event.target.value)} /></label></>}
      {decision === "delay" && <><label className="mt-5 block text-sm font-bold">Reason for delay *<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label><label className="mt-4 block text-sm font-bold">Expected availability date *<input type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={expectedAvailability} onChange={(event) => setExpectedAvailability(event.target.value)} /></label></>}
      {decision === "reject" && <label className="mt-5 block text-sm font-bold">Rejection reason *<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label>}
      {validation && <p role="alert" className="mt-3 text-sm text-red-700">{validation}</p>}{error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      <div className="mt-6 flex justify-end gap-3"><button className="btn btn-secondary" disabled={busy} onClick={closeDecision}>Cancel</button><button className={`btn ${decision === "approve" ? "btn-primary" : decision === "delay" ? "bg-orange-50 text-amber-900" : "btn-danger"}`} disabled={busy || Boolean(validation)} onClick={confirm}>{busy ? "Saving…" : `Confirm ${decision}`}</button></div>
    </dialog>}
  </>, document.body);
}
