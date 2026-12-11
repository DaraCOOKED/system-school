"use client";

import { useEffect, useState } from "react";
import { EmptyState, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";

type Material = { id: number; name: string; unit: string; stock_quantity: number; low_stock_threshold: number; active: boolean };
export default function InventoryPage() {
  const [rows, setRows] = useState<Material[]>([]);
  const [error, setError] = useState("");
  const [dialog, setDialog] = useState<"add" | "stock" | null>(null);
  const [selected, setSelected] = useState<Material | null>(null);
  const [name, setName] = useState("");
  const [unit, setUnit] = useState("");
  const [threshold, setThreshold] = useState(5);
  const [quantity, setQuantity] = useState(0);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState("");
  function refresh() { http<Material[]>("/admin/materials?size=100").then(setRows).catch(() => setError("Inventory could not be loaded.")); }
  useEffect(() => { refresh(); }, []);
  function openStock(material: Material) { setSelected(material); setQuantity(0); setReason(""); setDialog("stock"); }
  async function save(event: React.FormEvent) {
    event.preventDefault(); setBusy(true); setError("");
    try {
      if (dialog === "add") { await http("/admin/materials", { method: "POST", body: JSON.stringify({ name, unit, initialStock: quantity, lowStockThreshold: threshold }) }); setName(""); setUnit(""); setQuantity(0); setThreshold(5); }
      else if (selected) { await http(`/admin/materials/${selected.id}/stock-adjustments`, { method: "POST", body: JSON.stringify({ type: quantity > 0 && !reason.trim() ? "RESTOCK" : "ADJUSTMENT", quantityChange: quantity, reason }) }); }
      setDialog(null); refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Inventory change failed."); }
    finally { setBusy(false); }
  }
  const visible = rows.filter((row) => row.name.toLowerCase().includes(search.toLowerCase()));
  return <main><PageHeading title="Inventory Management" description="Manage materials, stock and reorder thresholds." action={<button onClick={() => { setQuantity(0); setDialog("add"); }} className="btn btn-primary">Add material</button>} /><div className="panel mb-5 p-4"><label className="block max-w-sm text-sm font-bold text-brand-900">Search materials<input className="field mt-2" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Material name" /></label></div>{error && <p role="alert" className="mb-4 text-red-700">{error}</p>}<div className="panel overflow-x-auto"><table className="data-table min-w-[650px]"><thead><tr><th>Material</th><th>Unit</th><th>Stock</th><th>Low stock at</th><th>Status</th><th>Action</th></tr></thead><tbody>{visible.map((row) => { const status = !row.active ? "Inactive" : row.stock_quantity === 0 ? "Out of stock" : row.stock_quantity <= row.low_stock_threshold ? "Low stock" : "In stock"; return <tr key={row.id}><td className="font-bold text-brand-900">{row.name}</td><td>{row.unit}</td><td>{row.stock_quantity}</td><td>{row.low_stock_threshold}</td><td><StatusBadge status={status} /></td><td><button className="font-bold text-brand-700" onClick={() => openStock(row)}>Change stock</button></td></tr>; })}</tbody></table>{!visible.length && !error && <EmptyState>No materials found.</EmptyState>}</div>{dialog && <div className="fixed inset-0 z-50 grid place-items-center bg-[#012b40]/65 p-4"><form onSubmit={save} role="dialog" aria-modal="true" aria-labelledby="inventory-dialog-title" className="panel w-full max-w-lg space-y-4 p-6"><h2 id="inventory-dialog-title" className="text-xl font-bold text-brand-900">{dialog === "add" ? "Add material" : `Change stock · ${selected?.name}`}</h2>{dialog === "add" && <><label className="block text-sm font-bold">Material name<input className="field mt-2" required maxLength={255} value={name} onChange={(event) => setName(event.target.value)} /></label><label className="block text-sm font-bold">Unit<input className="field mt-2" required maxLength={100} value={unit} onChange={(event) => setUnit(event.target.value)} /></label><label className="block text-sm font-bold">Low stock threshold<input className="field mt-2" type="number" min="0" step="1" required value={threshold} onChange={(event) => setThreshold(Number(event.target.value))} /></label></>}<label className="block text-sm font-bold">{dialog === "add" ? "Initial stock" : "Change in stock (negative to reduce)"}<input className="field mt-2" type="number" min={dialog === "add" ? 0 : -selected!.stock_quantity} step="1" required value={quantity} onChange={(event) => setQuantity(Number(event.target.value))} /></label>{dialog === "stock" && <label className="block text-sm font-bold">Reason {quantity < 0 && <span className="text-red-700">*</span>}<textarea className="field mt-2 min-h-24" maxLength={500} required={quantity < 0} value={reason} onChange={(event) => setReason(event.target.value)} /></label>}<div className="flex flex-wrap justify-end gap-3 pt-2"><button type="button" className="btn btn-secondary" onClick={() => setDialog(null)}>Cancel</button><button disabled={busy || (dialog === "stock" && (quantity === 0 || quantity < 0 && !reason.trim()))} className="btn btn-primary">{busy ? "Saving…" : dialog === "add" ? "Save material" : "Save stock change"}</button></div></form></div>}</main>;
}
