"use client";

import { useEffect, useState } from "react";
import { http } from "@/lib/http";

type Material = { id: number; name: string; unit: string; stock_quantity: number; low_stock_threshold: number; active: boolean };
export default function InventoryPage() {
  const [rows, setRows] = useState<Material[]>([]);
  const [error, setError] = useState("");
  const [name, setName] = useState("");
  const [unit, setUnit] = useState("");
  const [quantity, setQuantity] = useState(0);
  function refresh() { http<Material[]>("/admin/materials?size=100").then(setRows).catch(() => setError("Inventory could not be loaded.")); }
  useEffect(() => { refresh(); }, []);
  async function add(event: React.FormEvent) {
    event.preventDefault(); setError("");
    try { await http("/admin/materials", { method: "POST", body: JSON.stringify({ name, unit, initialStock: quantity, lowStockThreshold: 5 }) }); setName(""); setUnit(""); setQuantity(0); refresh(); }
    catch (failure) { setError(failure instanceof Error ? failure.message : "Could not add material."); }
  }
  async function adjust(material: Material) {
    const answer = window.prompt(`Stock change for ${material.name}. Use a negative number to reduce stock.`);
    if (answer === null) return;
    const quantityChange = Number(answer);
    if (!Number.isInteger(quantityChange) || quantityChange === 0) { setError("Enter a nonzero whole number."); return; }
    const reason = window.prompt("Reason for stock adjustment");
    if (!reason?.trim() || !window.confirm(`Apply ${quantityChange} to ${material.name}?`)) return;
    try { await http(`/admin/materials/${material.id}/stock-adjustments`, { method: "POST", body: JSON.stringify({ type: "ADJUSTMENT", quantityChange, reason }) }); refresh(); }
    catch (failure) { setError(failure instanceof Error ? failure.message : "Adjustment failed."); }
  }
  return <main><h1 className="text-3xl font-semibold text-brand-900">Inventory</h1><form onSubmit={add} className="mt-7 flex flex-wrap gap-3 rounded-xl border border-line bg-white p-5"><input aria-label="Material name" placeholder="Material name" required value={name} onChange={(event) => setName(event.target.value)} className="min-h-11 rounded-lg border border-line px-3" /><input aria-label="Unit" placeholder="Unit" required value={unit} onChange={(event) => setUnit(event.target.value)} className="min-h-11 rounded-lg border border-line px-3" /><input aria-label="Initial stock" type="number" min="0" value={quantity} onChange={(event) => setQuantity(Number(event.target.value))} className="min-h-11 w-32 rounded-lg border border-line px-3" /><button className="min-h-11 rounded-lg bg-brand-600 px-5 text-white">Add material</button></form>{error && <p role="alert" className="mt-4 text-red-700">{error}</p>}<div className="mt-6 overflow-x-auto rounded-xl border border-line bg-white"><table className="w-full min-w-[550px] text-left"><thead className="bg-brand-50"><tr><th className="p-4">Material</th><th className="p-4">Stock</th><th className="p-4">Status</th><th className="p-4">Action</th></tr></thead><tbody>{rows.map((row) => <tr key={row.id} className="border-t border-line"><td className="p-4">{row.name}</td><td className="p-4">{row.stock_quantity} {row.unit}</td><td className="p-4">{row.stock_quantity === 0 ? "Out of stock" : row.stock_quantity <= row.low_stock_threshold ? "Low" : "In stock"}</td><td className="p-4"><button onClick={() => adjust(row)} className="text-brand-700 hover:underline">Adjust stock</button></td></tr>)}</tbody></table>{rows.length === 0 && <p className="p-6 text-muted">No materials found.</p>}</div></main>;
}
