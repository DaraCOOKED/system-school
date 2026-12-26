"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { getForm, isServiceCode, type Answer, type FormField, type ServiceForm, type ServiceRequestDetail } from "@/features/services/api";
import { ApiError, http } from "@/lib/http";

export default function ServiceRequestDetailPage() {
  const { service, id } = useParams<{ service: string; id: string }>();
  const [form, setForm] = useState<ServiceForm | null>(null);
  const [request, setRequest] = useState<ServiceRequestDetail | null>(null);
  const [emailMode, setEmailMode] = useState<string | null>(null);
  const [decision, setDecision] = useState<"APPROVED" | "REJECTED" | null>(null);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  function refresh() {
    if (!isServiceCode(service)) return;
    http<ServiceRequestDetail>(`/admin/services/${service}/${id}`).then(setRequest)
      .catch(() => setError("Request details could not be loaded."));
  }
  useEffect(() => {
    if (!isServiceCode(service)) return;
    getForm(service).then(setForm).catch(() => setError("Form definition could not be loaded."));
    http<{ mode: string }>("/admin/material-requests/email-settings").then((settings) => setEmailMode(settings.mode)).catch(() => {});
    refresh();
  }, [service, id]);

  if (!isServiceCode(service)) return <main><PageHeading title="Service not found" /></main>;
  if (!request || !form) return <main role="status">{error || "Loading request…"}</main>;

  function visible(field: FormField, answers: Record<string, Answer>) {
    if (!field.visibleWhenKey) return true;
    const control = answers[field.visibleWhenKey];
    return control === field.visibleWhenValue || Array.isArray(control) && control.includes(field.visibleWhenValue!);
  }
  async function saveDecision() {
    if (!decision || busy) return;
    if (decision === "REJECTED" && (reason.trim().length < 5 || reason.trim().length > 500)) {
      setError("Enter a rejection reason between 5 and 500 characters."); return;
    }
    setBusy(true); setError(""); setMessage("");
    try {
      await http<void>(`/admin/services/${service}/${id}/decision`, { method: "POST", body: JSON.stringify({ status: decision, reason: reason.trim() }) });
      setMessage("Decision saved. Check notification status for email provider confirmation.");
      setDecision(null); setReason(""); refresh();
    } catch (failure) {
      setError(failure instanceof ApiError ? failure.message : "Decision could not be saved.");
    } finally { setBusy(false); }
  }
  async function retry(notificationId: number) {
    setBusy(true); setError("");
    try {
      await http<void>(`/admin/services/${service}/${id}/notifications/${notificationId}/retry`, { method: "POST" });
      refresh();
    } catch (failure) { setError(failure instanceof ApiError ? failure.message : "Email retry failed."); }
    finally { setBusy(false); }
  }

  return <main>
    <Link href={`/admin/services/${service}/requests`} className="mb-5 inline-flex items-center gap-2 text-sm font-bold text-brand-700"><ArrowLeft size={16} />Back to requests</Link>
    <PageHeading title={`Request #${request.id}`} description={`${form.title} · Submitted ${formatDate(request.created_at)}`} action={<StatusBadge status={request.status} />} />
    <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Requester information</h2><dl className="mt-4 grid gap-4 sm:grid-cols-3"><div><dt className="text-xs font-bold text-muted">Name</dt><dd className="mt-1 font-medium">{request.requester_name}</dd></div><div><dt className="text-xs font-bold text-muted">Email</dt><dd className="mt-1 break-all font-medium">{request.requester_email}</dd></div><div><dt className="text-xs font-bold text-muted">Request</dt><dd className="mt-1 font-medium">{request.summary}</dd></div></dl></section>
    <div className="mt-5 grid gap-5 lg:grid-cols-[minmax(0,2fr)_minmax(280px,1fr)]"><div className="space-y-5">{form.sections.map((section) => {
      if (section.showFor && !section.showFor.includes(String(request.answers.requestType ?? ""))) return null;
      const fields = section.fields.filter((field) => request.answers[field.key] !== undefined && visible(field, request.answers));
      if (!fields.length) return null;
      return <section key={section.title} className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">{section.title}</h2><dl className="mt-4 grid gap-4 sm:grid-cols-2">{fields.map((field) => <div key={field.key} className="min-w-0"><dt className="text-xs font-bold text-muted">{field.label}</dt><dd className="mt-1 break-words font-medium">{Array.isArray(request.answers[field.key]) ? (request.answers[field.key] as string[]).join(", ") : String(request.answers[field.key])}</dd></div>)}</dl></section>;
    })}{service === "event-support" && request.answers.eventDetails && <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Original event details</h2><p className="mt-3 whitespace-pre-wrap">{String(request.answers.eventDetails)}</p></section>}</div><aside className="space-y-5">
      {request.status === "PENDING" && <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Respond to request</h2><p className="mt-2 text-sm text-muted">A saved decision is final and queues an email to the requester's recorded address.</p><div className="mt-4 flex flex-wrap gap-2"><button className="btn btn-primary" disabled={busy} onClick={() => { setDecision("APPROVED"); setError(""); }}>Approve</button><button className="btn btn-danger" disabled={busy} onClick={() => { setDecision("REJECTED"); setError(""); }}>Reject</button></div></section>}
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Request history</h2>{request.history.length ? <ol className="mt-4 space-y-4">{request.history.map((entry) => <li key={entry.id} className="border-l-2 border-brand-100 pl-4"><StatusBadge status={entry.status} /><p className="mt-1 text-sm">{entry.actor_name} · {formatDate(entry.created_at)}</p>{entry.reason && <p className="mt-1 text-sm text-muted">{entry.reason}</p>}</li>)}</ol> : <EmptyState>No history found.</EmptyState>}</section>
      <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">Email notifications</h2>{request.notifications.length ? <div className="mt-4 space-y-3">{request.notifications.map((notice) => <div key={notice.id} className="rounded-lg border border-line p-3 text-sm"><p><strong>Status:</strong> {notice.status === "SENT" ? "Sent to provider" : notice.status.toLowerCase()}</p>{notice.sent_at && <p>{formatDate(notice.sent_at)}</p>}{notice.last_error && <p role="alert" className="mt-1 text-red-700">{notice.last_error}</p>}{notice.status !== "SENT" && emailMode !== "LOG" && <button className="btn btn-secondary mt-2" disabled={busy} onClick={() => retry(notice.id)}>Check / retry email</button>}</div>)}</div> : <p className="mt-3 text-sm text-muted">No decision email queued yet.</p>}</section>
    </aside></div>
    {message && <p role="status" className="mt-5 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{message}</p>}
    {error && <p role="alert" className="mt-5 text-red-700">{error}</p>}
    {decision && <div className="fixed inset-0 z-50 grid place-items-center bg-[#012b40]/65 p-4"><section role="dialog" aria-modal="true" aria-labelledby="decision-title" className="panel w-full max-w-md p-6"><h2 id="decision-title" className="text-xl font-bold text-brand-900">{decision === "APPROVED" ? "Approve request?" : "Reject request?"}</h2><p className="mt-2 text-sm text-muted">Request #{request.id} · {request.requester_name}</p><label className="mt-5 block text-sm font-bold">{decision === "APPROVED" ? "Response (optional)" : "Rejection reason *"}<textarea className="field mt-2 min-h-28" maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label><div className="mt-5 flex justify-end gap-3"><button className="btn btn-secondary" disabled={busy} onClick={() => setDecision(null)}>Cancel</button><button className={`btn ${decision === "APPROVED" ? "btn-primary" : "btn-danger"}`} disabled={busy || decision === "REJECTED" && reason.trim().length < 5} onClick={saveDecision}>{busy ? "Saving…" : "Confirm"}</button></div></section></div>}
  </main>;
}
