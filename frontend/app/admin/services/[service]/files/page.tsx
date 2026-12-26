"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading } from "@/components/common/ui";
import { ApiError, http } from "@/lib/http";

type Document = { id: number; reference: string; title: string; filing_type: string; academic_year: string; location: string; state: string; storage_at: string; retention_at: string; retention_near: number };

export default function FileManagementPage() {
  const { service } = useParams<{ service: string }>();
  const [documents, setDocuments] = useState<Document[]>([]);
  const [search, setSearch] = useState(""); const [state, setState] = useState(""); const [page, setPage] = useState(0);
  const [requestId, setRequestId] = useState(""); const [reference, setReference] = useState(""); const [confirmed, setConfirmed] = useState(false);
  const [error, setError] = useState(""); const [message, setMessage] = useState(""); const [busy, setBusy] = useState(false);
  function load() { http<Document[]>(`/admin/archive/documents?${new URLSearchParams({ search, state, page: String(page), size: "20" })}`).then(setDocuments).catch(() => setError("Documents could not be loaded.")); }
  useEffect(() => { if (service === "archived-files") load(); }, [service, search, state, page]);
  if (service !== "archived-files") return <PageHeading title="File management unavailable" />;
  async function move(event: React.FormEvent) {
    event.preventDefault(); setBusy(true); setError(""); setMessage("");
    try {
      const result = await http<{ documentReference: string }>("/admin/archive/movements", { method: "POST", body: JSON.stringify({ requestId: Number(requestId), documentReference: reference, confirmDisposal: confirmed }) });
      setMessage(`Movement recorded for ${result.documentReference}.`); setRequestId(""); setReference(""); setConfirmed(false); load();
    } catch (failure) { setError(failure instanceof ApiError ? failure.message : "Movement could not be recorded."); }
    finally { setBusy(false); }
  }
  return <main><PageHeading title="File Management" description="Physical archive records at OBK1-015. Approve requests before recording movement." />
    <form onSubmit={move} className="panel panel-pad mb-6"><h2 className="text-lg font-bold text-brand-900">Record physical movement</h2><p className="mt-1 text-sm text-muted">For Doc. IN, the reference is generated automatically. For OUT, RETURNED and DISPOSAL, enter the existing document reference. Disposal requires explicit confirmation.</p><div className="mt-4 grid gap-3 sm:grid-cols-2"><label className="text-sm font-semibold">Approved request ID<input className="field mt-2" type="number" min="1" step="1" required value={requestId} onChange={(event) => setRequestId(event.target.value)} /></label><label className="text-sm font-semibold">Document reference<input className="field mt-2" value={reference} onChange={(event) => setReference(event.target.value)} /></label></div><label className="mt-4 flex items-center gap-2 text-sm"><input type="checkbox" checked={confirmed} onChange={(event) => setConfirmed(event.target.checked)} />I manually confirm disposal, if this is a disposal request.</label><button className="btn btn-primary mt-4" disabled={busy}>{busy ? "Recording…" : "Record movement"}</button></form>
    <div className="mb-4 grid gap-3 sm:grid-cols-2"><label className="text-sm font-semibold">Search documents<input className="field mt-2" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} /></label><label className="text-sm font-semibold">State<select className="field mt-2" value={state} onChange={(event) => { setState(event.target.value); setPage(0); }}><option value="">All states</option>{["STORED", "RETRIEVED", "DISPOSED"].map((value) => <option key={value}>{value}</option>)}</select></label></div>
    {message && <p role="status" className="mb-4 text-green-700">{message}</p>}{error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div className="panel overflow-x-auto"><table className="data-table min-w-[850px]"><thead><tr><th>Reference</th><th>Title</th><th>Filing type</th><th>Academic year</th><th>Location</th><th>State</th><th>Retention</th></tr></thead><tbody>{documents.map((document) => <tr key={document.id}><td className="font-bold">{document.reference}</td><td>{document.title}</td><td>{document.filing_type}</td><td>{document.academic_year}</td><td>{document.location}</td><td>{document.state}</td><td>{formatDate(document.retention_at)}{Boolean(document.retention_near) && document.state !== "DISPOSED" && <span className="ml-2 rounded bg-amber-100 px-2 py-1 text-xs text-amber-900">Review retention</span>}</td></tr>)}</tbody></table>{!documents.length && <EmptyState>No document records match.</EmptyState>}</div>
    <div className="mt-4 flex items-center gap-3"><button className="btn btn-secondary" disabled={!page} onClick={() => setPage(page - 1)}>Previous</button><span>Page {page + 1}</span><button className="btn btn-secondary" disabled={documents.length < 20} onClick={() => setPage(page + 1)}>Next</button></div>
  </main>;
}
