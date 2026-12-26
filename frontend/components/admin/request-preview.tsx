"use client";

import Link from "next/link";
import { createPortal } from "react-dom";
import { useCallback, useEffect, useId, useLayoutEffect, useRef, useState } from "react";
import { CalendarDays, Check, Clock3, FileText, Mail, MapPin, Package, UserRound, X } from "lucide-react";
import { formatDate, StatusBadge } from "@/components/common/ui";
import { type Answer, type ServiceCode, type ServiceRequestDetail } from "@/features/services/api";
import { http } from "@/lib/http";
import { phnomPenhInput, pickupValidationMessage } from "@/lib/pickup-time";
import { allowedPreviewActions, type PreviewAction, type PreviewKind } from "@/lib/request-decisions";

type MaterialItem = { id: number; material_name: string; unit: string; quantity: number; current_stock: number; shortage: number };
type MaterialDetail = {
  id: number; status: string; requester_name: string; requester_email: string; you_are: string; section: string;
  items: MaterialItem[]; pickup_at: string | null; approval_instructions: string | null;
  delay_reason: string | null; expected_availability: string | null;
  rejection_reason: string | null; decided_at: string | null;
  email: { id: number; notification_type: string; status: string; sent_at: string | null; last_error: string | null }[];
};
type Kind = PreviewKind;
type Detail = MaterialDetail | ServiceRequestDetail;
type Position = { left: number; top: number; side: "left" | "right"; arrowTop: number };
type Decision = PreviewAction;

const OPEN_DELAY = 500;
const SWITCH_DELAY = 450;
const CLOSE_DELAY = 300;
const EXIT_DURATION = 150;
let activeKey: string | null = null;
let heldKey: string | null = null;
const previewEvent = "sob-quick-preview-open";

function isMaterial(detail: Detail): detail is MaterialDetail { return "items" in detail; }
function value(answers: Record<string, Answer>, key: string) {
  const entry = answers[key];
  return Array.isArray(entry) ? entry.join(", ") : entry || "";
}
function noticeText(status: string) {
  return ({ PENDING: "Queued", SENDING: "Sending", SENT: "Sent to provider", FAILED: "Delivery failed" } as Record<string, string>)[status] ?? status;
}

export function RequestPreview({ kind, id, href, label = "View", readOnly = false, onDecided, className = "font-semibold text-brand-700" }:
  { kind: Kind; id: number; href: string; label?: string; readOnly?: boolean; onDecided?: () => void; className?: string }) {
  const key = useId();
  const panelId = `quick-request-${key.replaceAll(":", "")}`;
  const link = useRef<HTMLAnchorElement>(null);
  const card = useRef<HTMLElement>(null);
  const dialog = useRef<HTMLDialogElement>(null);
  const openTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const switchTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const closeTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const exitTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const held = useRef(false);
  const restoringFocus = useRef(false);
  const submitting = useRef(false);
  const [visible, setVisible] = useState(false);
  const [closing, setClosing] = useState(false);
  const [position, setPosition] = useState<Position | null>(null);
  const [loaded, setLoaded] = useState<{ kind: Kind; id: number; detail: Detail } | null>(null);
  const detail = loaded?.kind === kind && loaded.id === id ? loaded.detail : null;
  const [loadError, setLoadError] = useState("");
  const [actionError, setActionError] = useState("");
  const [decision, setDecision] = useState<Decision | null>(null);
  const [pickupAt, setPickupAt] = useState("");
  const [instructions, setInstructions] = useState("");
  const [reason, setReason] = useState("");
  const [expectedAvailability, setExpectedAvailability] = useState("");
  const [now, setNow] = useState(() => Date.now());
  const [busy, setBusy] = useState(false);

  const clear = (timer: React.RefObject<ReturnType<typeof setTimeout> | null>) => {
    if (timer.current) clearTimeout(timer.current);
    timer.current = null;
  };
  const close = useCallback((immediate = false) => {
    clear(openTimer); clear(switchTimer); clear(closeTimer);
    if (held.current && !immediate) return;
    if (immediate) {
      clear(exitTimer); setVisible(false); setClosing(false);
      if (activeKey === key) activeKey = null;
      return;
    }
    setClosing(true);
    clear(exitTimer);
    exitTimer.current = setTimeout(() => {
      setVisible(false); setClosing(false);
      if (activeKey === key) activeKey = null;
    }, EXIT_DURATION);
  }, [key]);
  const scheduleClose = () => {
    clear(openTimer); clear(switchTimer); clear(closeTimer);
    closeTimer.current = setTimeout(() => close(), CLOSE_DELAY);
  };
  const stay = () => { clear(closeTimer); clear(exitTimer); setClosing(false); };
  const dismiss = () => {
    if (document.activeElement !== link.current) {
      restoringFocus.current = true;
      link.current?.focus();
      restoringFocus.current = false;
    }
    close();
  };
  const scheduleOpen = (keyboard = false) => {
    clear(openTimer); clear(switchTimer); clear(closeTimer);
    if (heldKey && heldKey !== key) return;
    if (visible && closing && activeKey === key) { stay(); return; }
    if (visible && !closing) return;
    const switching = activeKey !== null && activeKey !== key;
    if (switching) switchTimer.current = setTimeout(() => {
      window.dispatchEvent(new CustomEvent(previewEvent, { detail: key }));
    }, SWITCH_DELAY - EXIT_DURATION - 10);
    openTimer.current = setTimeout(() => {
      if (heldKey && heldKey !== key) return;
      if (activeKey !== key) {
        window.dispatchEvent(new CustomEvent(previewEvent, { detail: key }));
        activeKey = key;
      }
      clear(exitTimer); setClosing(false); setVisible(true);
    }, switching ? SWITCH_DELAY : keyboard ? 0 : OPEN_DELAY);
  };

  useEffect(() => {
    const onOther = (event: Event) => {
      if ((event as CustomEvent<string>).detail === key || held.current) return;
      if (activeKey === key) close();
      else { clear(openTimer); clear(switchTimer); }
    };
    window.addEventListener(previewEvent, onOther);
    return () => {
      window.removeEventListener(previewEvent, onOther);
      clear(openTimer); clear(switchTimer); clear(closeTimer); clear(exitTimer);
      if (activeKey === key) activeKey = null;
      if (heldKey === key) heldKey = null;
    };
  }, [key, close]);

  useEffect(() => {
    if (!visible) return;
    const controller = new AbortController();
    setLoaded(null); setLoadError(""); setActionError("");
    const path = kind === "material" ? `/admin/material-requests/${id}` : `/admin/services/${kind}/${id}`;
    http<Detail>(path, { signal: controller.signal }).then((value) => { if (!controller.signal.aborted) setLoaded({ kind, id, detail: value }); })
      .catch(() => { if (!controller.signal.aborted) setLoadError("Request preview could not be loaded."); });
    return () => controller.abort();
  }, [visible, kind, id]);

  const place = useCallback(() => {
    if (!link.current || !card.current) return;
    const anchor = link.current.getBoundingClientRect();
    const width = card.current.offsetWidth;
    const height = card.current.offsetHeight;
    const gap = 12;
    const leftSpace = anchor.left - gap - 12;
    const rightSpace = window.innerWidth - anchor.right - gap - 12;
    const side = leftSpace >= width || leftSpace >= rightSpace ? "left" : "right";
    const rawLeft = side === "left" ? anchor.left - gap - width : anchor.right + gap;
    const left = Math.max(12, Math.min(rawLeft, window.innerWidth - width - 12));
    const center = (anchor.top + anchor.bottom) / 2;
    const top = Math.max(12, Math.min(center - height / 2, window.innerHeight - height - 12));
    setPosition({ left, top, side, arrowTop: Math.max(20, Math.min(center - top, height - 20)) });
  }, []);
  useLayoutEffect(() => {
    if (!visible) return;
    place();
    const observer = new ResizeObserver(place);
    if (card.current) observer.observe(card.current);
    window.addEventListener("scroll", place, true);
    window.addEventListener("resize", place);
    return () => { observer.disconnect(); window.removeEventListener("scroll", place, true); window.removeEventListener("resize", place); };
  }, [visible, detail, place]);

  useEffect(() => {
    if (!decision) return;
    dialog.current?.showModal();
    setNow(Date.now());
    const timer = window.setInterval(() => setNow(Date.now()), 30_000);
    return () => window.clearInterval(timer);
  }, [decision]);

  function openDecision(next: Decision) {
    held.current = true; heldKey = key; clear(closeTimer); clear(exitTimer); setClosing(false);
    setActionError(""); setReason(""); setPickupAt(""); setExpectedAvailability(""); setInstructions("");
    setDecision(next);
  }
  function closeDecision() {
    if (busy) return;
    dialog.current?.close(); setDecision(null); held.current = false; if (heldKey === key) heldKey = null;
    if (!card.current?.matches(":hover") && document.activeElement !== link.current) scheduleClose();
  }
  const shortage = detail && isMaterial(detail) && detail.items.some((item) => item.shortage > 0);
  const validation = decision === "approve" ? shortage ? "Approval is unavailable until all materials are in stock." : pickupValidationMessage(pickupAt, now)
    : decision === "delay" ? reason.trim().length < 5 || reason.trim().length > 500 ? "Enter a delay reason between 5 and 500 characters."
      : !expectedAvailability || expectedAvailability < phnomPenhInput(new Date(now)).slice(0, 10) ? "Choose an availability date today or later in Phnom Penh." : null
    : (decision === "reject" || decision === "service-reject") && (reason.trim().length < 5 || reason.trim().length > 500)
      ? "Enter a rejection reason between 5 and 500 characters." : null;

  async function confirm() {
    if (!detail || !decision || validation || submitting.current) return;
    submitting.current = true; setBusy(true); setActionError("");
    const path = kind === "material" ? `/admin/material-requests/${id}/${decision}` : `/admin/services/${kind}/${id}/decision`;
    const body = kind === "material"
      ? decision === "approve" ? { pickupAt, instructions: instructions.trim() || null }
        : decision === "delay" ? { reason: reason.trim(), expectedAvailability } : { reason: reason.trim() }
      : { status: decision === "service-approve" ? "APPROVED" : "REJECTED", reason: reason.trim() };
    try {
      await http<void>(path, { method: "POST", body: JSON.stringify(body) });
      held.current = false; if (heldKey === key) heldKey = null; dialog.current?.close(); setDecision(null); close(true); onDecided?.();
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : "Decision could not be saved.");
      const path = kind === "material" ? `/admin/material-requests/${id}` : `/admin/services/${kind}/${id}`;
      http<Detail>(path).then((value) => setLoaded({ kind, id, detail: value })).catch(() => {});
    } finally { submitting.current = false; setBusy(false); }
  }

  return <>
    <Link ref={link} href={href} className={className} aria-controls={visible ? panelId : undefined} aria-expanded={visible} aria-haspopup="dialog"
      onMouseEnter={() => scheduleOpen()} onMouseLeave={scheduleClose} onFocus={() => { if (!restoringFocus.current) scheduleOpen(true); }} onBlur={scheduleClose}
      onKeyDown={(event) => { if (event.key === "Escape") { event.preventDefault(); dismiss(); } }}
      onClick={() => close(true)}>{label}</Link>
    {visible && createPortal(<>
      <section ref={card} id={panelId} role="dialog" aria-label={`Request #${id} quick preview`}
        className={`quick-request-preview fixed z-[70] w-[min(400px,calc(100vw-24px))] ${closing ? "quick-request-preview-exit" : "quick-request-preview-enter"}`}
        style={{ left: position?.left ?? -1000, top: position?.top ?? 0, visibility: position ? "visible" : "hidden" }}
        onMouseEnter={stay} onMouseLeave={scheduleClose} onFocus={stay} onBlur={(event) => { if (!event.currentTarget.contains(event.relatedTarget)) scheduleClose(); }}
        onKeyDown={(event) => { if (event.key === "Escape" && !decision) dismiss(); }}>
        <span aria-hidden="true" className={`quick-request-arrow quick-request-arrow-${position?.side ?? "left"}`} style={{ top: position?.arrowTop ?? 20 }} />
        <div className="max-h-[calc(100dvh-24px)] overflow-y-auto p-5">
          <div className="flex items-start justify-between gap-3 border-b border-line pb-3">
            <div className="min-w-0"><p className="text-xs font-bold uppercase tracking-wide text-brand-700">{kind === "material" ? "Material request" : kind === "event-support" ? "Event support" : kind === "archived-files" ? "Archived file" : "Copying request"}</p><h2 className="mt-0.5 text-lg font-bold leading-tight text-brand-900">Request #{id}</h2></div>
            <button type="button" aria-label="Close preview" className="rounded-md p-1 text-muted hover:bg-brand-50" onClick={dismiss}><X size={18} /></button>
          </div>
          {!detail && !loadError && <p role="status" className="mt-4 text-sm text-muted">Loading request…</p>}
          {loadError && <p role="alert" className="mt-4 text-sm text-red-700">{loadError}</p>}
          {detail && <>
            <div className="mt-3 flex items-center justify-between gap-2"><StatusBadge status={detail.status} /><span className="inline-flex items-center gap-1 text-xs text-muted"><UserRound size={13} />{detail.requester_name}</span></div>
            <p className="mt-1 truncate text-xs text-muted">{detail.requester_email}</p>
            {isMaterial(detail) ? <MaterialFields request={detail} /> : <ServiceFields kind={kind as ServiceCode} request={detail} />}
            {detail.status === "APPROVED" && <div className="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900"><p className="flex items-center gap-2 font-semibold"><Check size={16} />Approved{detail.decided_at && ` · ${formatDate(detail.decided_at)}`}</p>{isMaterial(detail) && detail.pickup_at && <p className="mt-2 flex items-center gap-2 font-semibold"><CalendarDays size={16} />Pickup: {formatDate(detail.pickup_at)}</p>}{isMaterial(detail) && detail.approval_instructions && <p className="mt-1">{detail.approval_instructions}</p>}{!isMaterial(detail) && detail.decision_reason && <p className="mt-1">{detail.decision_reason}</p>}</div>}
            {detail.status === "DELAYED" && isMaterial(detail) && <div className="mt-4 rounded-lg bg-amber-50 p-3 text-sm text-amber-900"><p className="flex items-center gap-2 font-semibold"><Clock3 size={16} />Delayed</p><p className="mt-1">{detail.delay_reason}</p>{detail.expected_availability && <p className="mt-1">Expected availability: {String(detail.expected_availability).slice(0, 10)}</p>}</div>}
            {detail.status === "REJECTED" && <div className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-800"><p className="flex items-center gap-2 font-semibold"><X size={16} />Rejected{detail.decided_at && ` · ${formatDate(detail.decided_at)}`}</p><p className="mt-1">{isMaterial(detail) ? detail.rejection_reason || "No reason recorded" : detail.decision_reason || "No reason recorded"}</p></div>}
            <div className="mt-4 border-t border-line pt-3 text-xs text-muted"><p className="flex items-center gap-2 font-semibold text-brand-900"><Mail size={15} />Email notification</p>{(isMaterial(detail) ? detail.email : detail.notifications).length ? (isMaterial(detail) ? detail.email : detail.notifications).map((notice) => <p key={notice.id} className="mt-1">{noticeText(notice.status)}{notice.sent_at && ` · ${formatDate(notice.sent_at)}`}{notice.last_error && <span className="block text-red-700">{notice.last_error}</span>}</p>) : <p className="mt-1">No decision email queued yet.</p>}</div>
            {allowedPreviewActions(kind, detail.status, readOnly).length > 0 && <div className="mt-4 flex flex-wrap gap-2 border-t border-line pt-4">
              <button type="button" className="btn btn-primary min-h-9 px-3 py-1.5 text-sm" disabled={busy || Boolean(shortage)} title={shortage ? "Restock short materials before approval" : undefined} onClick={() => openDecision(isMaterial(detail) ? "approve" : "service-approve")}>Approve</button>
              {isMaterial(detail) && detail.status === "PENDING" && <button type="button" className="btn min-h-9 bg-amber-50 px-3 py-1.5 text-sm text-amber-900 hover:bg-amber-100" disabled={busy} onClick={() => openDecision("delay")}>Delay</button>}
              <button type="button" className="btn btn-danger min-h-9 px-3 py-1.5 text-sm" disabled={busy} onClick={() => openDecision(isMaterial(detail) ? "reject" : "service-reject")}>Reject</button>
              {shortage && <p className="w-full text-xs text-red-700">Approval needs sufficient stock.</p>}
            </div>}
            <Link href={href} className="mt-3 inline-block text-sm font-semibold text-brand-700">Open full details →</Link>
          </>}
        </div>
      </section>
      {decision && detail && <dialog ref={dialog} aria-labelledby={`quick-decision-${kind}-${id}`} onCancel={(event) => { if (busy) event.preventDefault(); else closeDecision(); }} className="panel fixed inset-0 m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-md overflow-y-auto p-6 backdrop:bg-[#012b40]/65">
        <h2 id={`quick-decision-${kind}-${id}`} className="text-xl font-bold text-brand-900">{decision === "approve" || decision === "service-approve" ? "Approve" : decision === "delay" ? "Delay" : "Reject"} request #{id}?</h2>
        <p className="mt-2 text-sm text-muted">{decision === "approve" ? "Approval deducts stock and schedules pickup." : decision === "delay" ? "The request stays open for a later decision." : decision === "service-approve" ? "A saved decision is final." : "The rejection is final."}</p>
        <p className="mt-3 text-sm">{detail.requester_name}</p>
        <p className="mt-3 text-sm text-brand-900">An email is queued after the decision is saved.</p>
        {decision === "approve" && <><label className="mt-5 block text-sm font-bold">Pickup date and time (Phnom Penh) *<input type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={pickupAt.split("T")[0] || ""} onChange={(event) => setPickupAt(`${event.target.value}T${pickupAt.split("T")[1] || ""}`)} /><input type="time" className="field mt-2" value={pickupAt.split("T")[1] || ""} onChange={(event) => setPickupAt(`${pickupAt.split("T")[0] || ""}T${event.target.value}`)} /></label><label className="mt-4 block text-sm font-bold">Additional instructions (optional)<textarea className="field mt-2" maxLength={2000} value={instructions} onChange={(event) => setInstructions(event.target.value)} /></label></>}
        {decision === "delay" && <><label className="mt-5 block text-sm font-bold">Reason for delay *<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label><label className="mt-4 block text-sm font-bold">Expected availability date *<input type="date" className="field mt-2" min={phnomPenhInput(new Date(now)).slice(0, 10)} value={expectedAvailability} onChange={(event) => setExpectedAvailability(event.target.value)} /></label></>}
        {(decision === "reject" || decision === "service-reject") && <label className="mt-5 block text-sm font-bold">Rejection reason *<textarea className="field mt-2 min-h-28" minLength={5} maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label>}
        {decision === "service-approve" && <label className="mt-5 block text-sm font-bold">Response (optional)<textarea className="field mt-2 min-h-28" maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label>}
        {validation && <p role="alert" className="mt-3 text-sm text-red-700">{validation}</p>}{actionError && <p role="alert" className="mt-3 text-sm text-red-700">{actionError}</p>}
        <div className="mt-6 flex justify-end gap-3"><button type="button" className="btn btn-secondary" disabled={busy} onClick={closeDecision}>Cancel</button><button type="button" className={`btn ${decision === "approve" || decision === "service-approve" ? "btn-primary" : decision === "delay" ? "bg-amber-50 text-amber-900" : "btn-danger"}`} disabled={busy || Boolean(validation)} onClick={confirm}>{busy ? "Saving…" : "Confirm"}</button></div>
      </dialog>}
    </>, document.body)}
  </>;
}

function MaterialFields({ request }: { request: MaterialDetail }) {
  return <><div className="mt-3 grid grid-cols-2 gap-2 text-xs"><p><span className="text-muted">Role</span><br />{request.you_are || "—"}</p><p><span className="text-muted">Department</span><br />{request.section || "—"}</p></div><div className="mt-4 space-y-2"><p className="flex items-center gap-2 text-sm font-semibold text-brand-900"><Package size={16} />Materials · {request.items.length}</p>{request.items.map((item) => <div key={item.id} className="flex items-start justify-between gap-3 rounded-lg border border-line bg-brand-50/50 px-3 py-2 text-sm"><span className="min-w-0 font-medium">{item.material_name}<span className="block text-xs text-muted">{item.quantity} {item.unit}</span></span><span className={`shrink-0 text-xs font-semibold ${item.shortage ? "text-red-700" : "text-emerald-700"}`}>{item.shortage ? `Short ${item.shortage}` : "Available"}</span></div>)}</div></>;
}

const fields: Record<ServiceCode, { key: string; label: string; icon?: typeof FileText }[]> = {
  "event-support": [
    { key: "eventType", label: "Event type" }, { key: "eventPurpose", label: "Purpose" },
    { key: "eventDate", label: "Date", icon: CalendarDays }, { key: "eventTime", label: "Time" },
    { key: "eventVenue", label: "Venue", icon: MapPin }, { key: "eventParticipants", label: "Participants" },
    { key: "transportNeeded", label: "Transportation" }, { key: "departureDate", label: "Departure date" },
    { key: "departureTime", label: "Departure time" }, { key: "returnTime", label: "Return time" },
    { key: "destination", label: "Destination" }, { key: "destinationLink", label: "Address link" },
    { key: "participants", label: "Travel participants" }, { key: "eventRoom", label: "Room" },
    { key: "letterProcess", label: "Documents" }, { key: "letterOther", label: "Other document" },
    { key: "guestTitle", label: "Guest title" }, { key: "guestName", label: "Guest" },
    { key: "guestPosition", label: "Guest position" }, { key: "guestCompany", label: "Guest company" },
    { key: "guestTopic", label: "Topic" },
  ],
  "archived-files": [
    { key: "requestType", label: "Action" }, { key: "fileTitle", label: "Document" },
    { key: "referenceNumber", label: "Document reference" }, { key: "filingType", label: "Filing type" },
    { key: "academicYear", label: "Academic year" }, { key: "boxCount", label: "Files / boxes" },
    { key: "storingDate", label: "Storing date" }, { key: "expectedStoringDate", label: "Expected storing" },
    { key: "expectedReturningDate", label: "Expected return" }, { key: "takingOutDate", label: "Taking out" },
    { key: "expectedTakingOutDate", label: "Expected taking out" }, { key: "returningBackDate", label: "Returning back" },
  ],
  copying: [
    { key: "role", label: "Requester role" }, { key: "studentClass", label: "Student class" },
    { key: "section", label: "Department" }, { key: "documentType", label: "Document / teacher" },
    { key: "originalPapers", label: "Original papers" }, { key: "oneSidedPapers", label: "Single-sided" },
    { key: "twoSidedPapers", label: "Double-sided" },
  ],
};

function ServiceFields({ kind, request }: { kind: ServiceCode; request: ServiceRequestDetail }) {
  return <div className="mt-4 space-y-2"><p className="flex items-center gap-2 text-sm font-semibold text-brand-900"><FileText size={16} />{request.summary}</p><dl className="grid grid-cols-2 gap-x-3 gap-y-2 rounded-lg border border-line bg-brand-50/50 p-3 text-xs">{fields[kind].filter(({ key }) => value(request.answers, key)).map(({ key, label, icon: Icon }) => <div key={key} className={key === "eventPurpose" || key === "documentType" || key === "fileTitle" ? "col-span-2" : ""}><dt className="flex items-center gap-1 font-semibold text-muted">{Icon && <Icon size={12} />}{label}</dt><dd className="mt-0.5 break-words font-medium text-ink">{value(request.answers, key)}</dd></div>)}</dl></div>;
}
