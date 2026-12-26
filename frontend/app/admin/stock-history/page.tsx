"use client";

import { useEffect, useState } from "react";
import { Search } from "lucide-react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { http } from "@/lib/http";

type Material = { id: number; name: string };
type Movement = { id: number; material_id: number; material_name: string; unit: string; movement_type: string; quantity_change: number; quantity_before: number; quantity_after: number; reason: string | null; request_id: number | null; created_at: string };
const pageSize = 20;

export default function StockHistoryPage() {
  const [materials, setMaterials] = useState<Material[]>([]);
  const [materialId, setMaterialId] = useState("");
  const [movementType, setMovementType] = useState("");
  const [search, setSearch] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<Movement[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    async function loadMaterials() {
      try {
        const all: Material[] = [];
        for (let next = 0; ; next++) {
          const batch = await http<Material[]>(`/admin/materials?page=${next}&size=100`);
          all.push(...batch);
          if (batch.length < 100) break;
        }
        if (active) setMaterials(all);
      } catch { if (active) setError("Materials could not be loaded."); }
    }
    loadMaterials();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (from && to && from > to) return;
    let active = true;
    const timer = window.setTimeout(() => {
      const params = new URLSearchParams({ page: String(page), size: String(pageSize) });
      if (materialId) params.set("materialId", materialId);
      if (movementType) params.set("movementType", movementType);
      if (search.trim()) params.set("search", search.trim());
      if (from) params.set("from", from);
      if (to) params.set("to", to);
      setLoading(true); setError("");
      http<Movement[]>(`/admin/materials/movements?${params}`).then((data) => { if (active) setRows(data); })
        .catch(() => { if (active) setError("Stock history could not be loaded."); })
        .finally(() => { if (active) setLoading(false); });
    }, search ? 300 : 0);
    return () => { active = false; window.clearTimeout(timer); };
  }, [materialId, movementType, search, from, to, page]);

  return <main>
    <PageHeading title="Stock Movement History" description="Track every inventory stock change." />
    <section className="panel mb-5 grid gap-3 p-4 sm:grid-cols-2 xl:grid-cols-[minmax(180px,1fr)_160px_180px_150px_150px]" aria-label="Stock history filters">
      <label className="text-sm font-semibold text-brand-900">Search<div className="relative mt-2"><Search size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted" /><input className="field field-icon-left" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} maxLength={100} placeholder="Material or reference ID" /></div></label>
      <label className="text-sm font-semibold text-brand-900">Material<select className="field mt-2" value={materialId} onChange={(event) => { setMaterialId(event.target.value); setPage(0); }}><option value="">All materials</option>{materials.map((material) => <option key={material.id} value={material.id}>{material.name}</option>)}</select></label>
      <label className="text-sm font-semibold text-brand-900">Movement type<select className="field mt-2" value={movementType} onChange={(event) => { setMovementType(event.target.value); setPage(0); }}><option value="">All movement types</option><option value="INITIAL">Initial stock</option><option value="RESTOCK">Stock in</option><option value="ADJUSTMENT">Adjustment</option><option value="REQUEST_APPROVED">Stock out (approved request)</option></select></label>
      <label className="text-sm font-semibold text-brand-900">From<input className="field mt-2" type="date" value={from} max={to || undefined} onChange={(event) => { setFrom(event.target.value); setPage(0); }} /></label>
      <label className="text-sm font-semibold text-brand-900">To<input className="field mt-2" type="date" value={to} min={from || undefined} onChange={(event) => { setTo(event.target.value); setPage(0); }} /></label>
    </section>
    {from && to && from > to && <p role="alert" className="mb-4 text-sm text-red-700">The end date must be on or after the start date.</p>}
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div className="panel overflow-x-auto"><table className="data-table min-w-[860px]"><thead><tr><th>Movement ID</th><th>Material</th><th>Type</th><th>Qty</th><th>Previous</th><th>New</th><th>Reference</th><th>Date &amp; Time</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id}><td className="font-semibold">SM-{row.id.toString().padStart(4, "0")}</td><td className="font-semibold">{row.material_name}</td><td><StatusBadge status={row.movement_type} /></td><td className={row.quantity_change > 0 ? "font-bold text-emerald-700" : "font-bold text-red-700"}>{row.quantity_change > 0 ? "+" : ""}{row.quantity_change} {row.unit}</td><td>{row.quantity_before}</td><td>{row.quantity_after}</td><td>{row.request_id ? <RequestPreview kind="material" id={row.request_id} href={`/admin/requests/${row.request_id}`} label={`Request #${row.request_id}`} readOnly className="font-semibold text-brand-700" /> : row.reason || "—"}</td><td>{formatDate(row.created_at)}</td></tr>)}</tbody></table>{!rows.length && !error && !loading && <EmptyState>No stock movements match these filters.</EmptyState>}{loading && <p role="status" className="p-5 text-sm text-muted">Loading movements…</p>}</div>
    <div className="mt-5 flex items-center gap-3"><button className="btn btn-secondary" disabled={page === 0 || loading} onClick={() => setPage(page - 1)}>Previous</button><span className="text-sm text-muted">Page {page + 1}</span><button className="btn btn-secondary" disabled={loading || rows.length < pageSize} onClick={() => setPage(page + 1)}>Next</button></div>
  </main>;
}
