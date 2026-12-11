"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";

type Material = { id: number; name: string };
type Movement = { id: number; material_id: number; material_name: string; unit: string; movement_type: string; quantity_change: number; quantity_before: number; quantity_after: number; reason: string | null; request_id: number | null; created_at: string };
export default function StockHistoryPage() {
  const [materials, setMaterials] = useState<Material[]>([]);
  const [materialId, setMaterialId] = useState("");
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<Movement[]>([]);
  const [error, setError] = useState("");
  useEffect(() => { http<Material[]>("/admin/materials?size=100").then(setMaterials).catch(() => setError("Materials could not be loaded.")); }, []);
  useEffect(() => { setError(""); http<Movement[]>(`/admin/materials/movements?page=${page}&size=20${materialId ? `&materialId=${materialId}` : ""}`).then(setRows).catch(() => setError("Stock history could not be loaded.")); }, [materialId, page]);
  return <main><PageHeading title="Stock History" description="Every recorded inventory change, newest first." /><div className="panel mb-5 p-4"><label className="block max-w-sm text-sm font-semibold text-brand-900">Material<select className="field mt-2" value={materialId} onChange={(event) => { setMaterialId(event.target.value); setPage(0); }}><option value="">All materials</option>{materials.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}</select></label></div>{error && <p role="alert" className="mb-4 text-red-700">{error}</p>}<div className="panel overflow-x-auto"><table className="data-table min-w-[760px]"><thead><tr><th>Date</th><th>Material</th><th>Type</th><th>Change</th><th>Before</th><th>After</th><th>Reference</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id}><td>{formatDate(row.created_at)}</td><td className="font-semibold">{row.material_name}</td><td><StatusBadge status={row.movement_type} /></td><td className={row.quantity_change > 0 ? "font-bold text-emerald-700" : "font-bold text-red-700"}>{row.quantity_change > 0 ? "+" : ""}{row.quantity_change} {row.unit}</td><td>{row.quantity_before}</td><td>{row.quantity_after}</td><td>{row.request_id ? <Link className="font-semibold text-brand-700" href={`/admin/requests/${row.request_id}`}>Request #{row.request_id}</Link> : row.reason || "—"}</td></tr>)}</tbody></table>{!rows.length && !error && <EmptyState>No stock movements found.</EmptyState>}</div><div className="mt-5 flex items-center gap-3"><button className="btn btn-secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button><span className="text-sm text-muted">Page {page + 1}</span><button className="btn btn-secondary" disabled={rows.length < 20} onClick={() => setPage(page + 1)}>Next</button></div></main>;
}
