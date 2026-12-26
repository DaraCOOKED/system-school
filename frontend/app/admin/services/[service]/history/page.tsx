"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { type ServiceRequestRow } from "@/features/services/api";
import { http } from "@/lib/http";

type Movement = { id: number; action: string; request_id: number; occurred_at: string; reference: string; title: string; location: string; actor_name: string };
type CopyRow = ServiceRequestRow & { answers: string };

export default function ServiceHistoryPage() {
  const { service } = useParams<{ service: string }>();
  const [rows, setRows] = useState<(Movement | CopyRow)[]>([]);
  const [search, setSearch] = useState(""); const [page, setPage] = useState(0); const [error, setError] = useState("");
  const [from, setFrom] = useState(""); const [to, setTo] = useState("");
  useEffect(() => {
    if (service !== "archived-files" && service !== "copying") return;
    const path = service === "archived-files" ? "/admin/archive/movements" : "/admin/services/copying";
    const params = new URLSearchParams({ search, page: String(page), size: "20" });
    if (from) params.set("from", from); if (to) params.set("to", to);
    http<(Movement | CopyRow)[]>(`${path}?${params}`).then(setRows).catch(() => setError("History could not be loaded."));
  }, [service, search, page, from, to]);
  if (service !== "archived-files" && service !== "copying") return <PageHeading title="History unavailable" />;
  const archive = service === "archived-files";
  return <main><PageHeading title={archive ? "File History" : "Copying History"} description={archive ? "Append-only physical document movements." : "Saved copying requests and their decisions."} />
    <div className="mb-5 grid gap-3 sm:grid-cols-3"><label className="text-sm font-semibold">Search<input className="field mt-2" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} /></label><label className="text-sm font-semibold">From<input className="field mt-2" type="date" value={from} onChange={(event) => { setFrom(event.target.value); setPage(0); }} /></label><label className="text-sm font-semibold">To<input className="field mt-2" type="date" value={to} onChange={(event) => { setTo(event.target.value); setPage(0); }} /></label></div>
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div className="panel overflow-x-auto"><table className="data-table min-w-[700px]"><thead><tr>{(archive ? ["Date", "Reference", "Document", "Movement", "Responsible", "Request"] : ["Date", "Request", "Requester", "Document", "Single-sided", "Double-sided", "Status", "Details"]).map((name) => <th key={name}>{name}</th>)}</tr></thead><tbody>{rows.map((row) => archive ? <tr key={(row as Movement).id}><td>{formatDate((row as Movement).occurred_at)}</td><td>{(row as Movement).reference}</td><td>{(row as Movement).title}</td><td>{(row as Movement).action}</td><td>{(row as Movement).actor_name}</td><td><RequestPreview kind="archived-files" id={(row as Movement).request_id} href={`/admin/services/archived-files/${(row as Movement).request_id}`} label="View" readOnly /></td></tr> : <tr key={(row as CopyRow).id}><td>{formatDate((row as CopyRow).created_at)}</td><td>#{(row as CopyRow).id}</td><td>{(row as CopyRow).requester_name}</td><td>{(row as CopyRow).summary}</td><td>{copyCount((row as CopyRow).answers, "oneSidedPapers")}</td><td>{copyCount((row as CopyRow).answers, "twoSidedPapers")}</td><td><StatusBadge status={(row as CopyRow).status} /></td><td><RequestPreview kind="copying" id={(row as CopyRow).id} href={`/admin/services/copying/${(row as CopyRow).id}`} label="View" readOnly /></td></tr>)}</tbody></table>{!rows.length && <EmptyState>No history found.</EmptyState>}</div>
    <div className="mt-4 flex items-center gap-3"><button className="btn btn-secondary" disabled={!page} onClick={() => setPage(page - 1)}>Previous</button><span>Page {page + 1}</span><button className="btn btn-secondary" disabled={rows.length < 20} onClick={() => setPage(page + 1)}>Next</button></div>
  </main>;
}

function copyCount(answers: string, key: string) {
  try { return String(JSON.parse(answers)[key] ?? "—"); } catch { return "—"; }
}
