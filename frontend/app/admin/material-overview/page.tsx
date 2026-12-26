"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { AlertTriangle, ArrowRight, Boxes, CheckCircle2, ClipboardList, Clock3, XCircle } from "lucide-react";
import { EmptyState, formatDate, PageHeading, StatusBadge } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { http } from "@/lib/http";

type Summary = { pending: number; delayed: number; approved: number; rejected: number; lowStock: number };
type RequestRow = { id: number; status: string; requester_name: string; created_at: string; item_count: number };
type Material = { id: number; name: string; unit: string; stock_quantity: number; low_stock_threshold: number; active: boolean };

export default function MaterialOverviewPage() {
  const [summary, setSummary] = useState<Summary | null>(null);
  const [requests, setRequests] = useState<RequestRow[]>([]);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);
  const [success, setSuccess] = useState("");
  useEffect(() => { Promise.all([http<Summary>("/admin/dashboard/summary"), http<RequestRow[]>("/admin/material-requests?size=5"), http<Material[]>("/admin/materials?size=100")]).then(([stats, recent, stock]) => { setSummary(stats); setRequests(recent); setMaterials(stock); }).catch(() => setError("Material overview could not be loaded.")); }, [refresh]);
  const low = materials.filter((m) => m.active && m.stock_quantity <= m.low_stock_threshold).slice(0, 5);
  const stats = [
    { label: "Total requests", value: summary ? summary.pending + summary.delayed + summary.approved + summary.rejected : "—", icon: ClipboardList, color: "text-brand-700" },
    { label: "Pending", value: summary?.pending ?? "—", icon: Clock3, color: "text-[#b45100]" },
    { label: "Delayed", value: summary?.delayed ?? "—", icon: Clock3, color: "text-[#b45100]" },
    { label: "Approved", value: summary?.approved ?? "—", icon: CheckCircle2, color: "text-emerald-700" },
    { label: "Rejected", value: summary?.rejected ?? "—", icon: XCircle, color: "text-red-700" },
    { label: "Materials shown", value: materials.length || "—", icon: Boxes, color: "text-brand-700" },
    { label: "Low stock", value: summary?.lowStock ?? "—", icon: AlertTriangle, color: "text-[#b45100]" },
  ];
  return <main><PageHeading title="Material Overview" description="Requests and inventory at a glance." />{error && <p role="alert" className="mb-5 text-red-700">{error}</p>}{success && <p role="status" className="mb-5 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">{success}</p>}<div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{stats.map(({ label, value, icon: Icon, color }) => <div key={label} className="panel panel-pad flex items-center gap-4"><span className={`grid size-12 place-items-center rounded-xl bg-brand-50 ${color}`}><Icon size={24} /></span><div><p className="text-sm text-muted">{label}</p><p className="text-2xl font-bold text-brand-900">{value}</p></div></div>)}</div><div className="mt-6 grid gap-5 xl:grid-cols-2"><section className="panel overflow-hidden"><div className="flex items-center justify-between gap-3 p-5"><h2 className="text-lg font-bold text-brand-900">Recent requests</h2><Link href="/admin/requests" className="inline-flex items-center gap-1 text-sm font-semibold text-brand-700">View all<ArrowRight size={15} /></Link></div>{requests.length ? <ul className="divide-y divide-line">{requests.map((r) => <li key={r.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-3"><div><RequestPreview kind="material" id={r.id} href={`/admin/requests/${r.id}`} label={`Request #${r.id}`} className="font-bold text-brand-700" onDecided={() => { setSuccess(`Request #${r.id} response saved.`); setRefresh((value) => value + 1); }} /><p className="text-sm text-muted">{r.requester_name} · {r.item_count} items · {formatDate(r.created_at)}</p></div><StatusBadge status={r.status} /></li>)}</ul> : <EmptyState>No requests yet.</EmptyState>}</section><section className="panel overflow-hidden"><div className="flex items-center justify-between gap-3 p-5"><h2 className="text-lg font-bold text-brand-900">Low stock materials</h2><Link href="/admin/inventory" className="inline-flex items-center gap-1 text-sm font-semibold text-brand-700">View inventory<ArrowRight size={15} /></Link></div>{low.length ? <ul className="divide-y divide-line">{low.map((m) => <li key={m.id} className="flex items-center justify-between gap-3 px-5 py-3"><span className="font-medium">{m.name}</span><span className="font-bold text-[#a94e00]">{m.stock_quantity} {m.unit}</span></li>)}</ul> : <EmptyState>No low stock materials.</EmptyState>}</section></div></main>;
}
