"use client";

import Image from "next/image";
import { useEffect, useState } from "react";
import { ImageIcon, Search } from "lucide-react";
import { EmptyState, PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";

type Material = { id: number; name: string; category: string | null; budget_code: string | null; unit: string; description: string | null; image_filename: string | null; stock_quantity: number; low_stock_threshold: number; active: boolean };
type Dialog = "add" | "edit" | "stock" | "image" | null;
const categories = ["Hygiene", "Office", "Study"];

export default function InventoryPage() {
  const [rows, setRows] = useState<Material[]>([]);
  const [error, setError] = useState("");
  const [dialog, setDialog] = useState<Dialog>(null);
  const [selected, setSelected] = useState<Material | null>(null);
  const [name, setName] = useState("");
  const [unit, setUnit] = useState("");
  const [category, setCategory] = useState("");
  const [budgetCode, setBudgetCode] = useState("");
  const [description, setDescription] = useState("");
  const [threshold, setThreshold] = useState(5);
  const [active, setActive] = useState(true);
  const [quantity, setQuantity] = useState(0);
  const [reason, setReason] = useState("");
  const [image, setImage] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState("");
  const [categoryFilter, setCategoryFilter] = useState("All");
  const [statusFilter, setStatusFilter] = useState("All");
  const [page, setPage] = useState(0);
  async function refresh() {
    try {
      const all: Material[] = [];
      for (let next = 0; ; next++) {
        const batch = await http<Material[]>(`/admin/materials?page=${next}&size=100`);
        all.push(...batch);
        if (batch.length < 100) break;
      }
      setRows(all);
    } catch { setError("Inventory could not be loaded."); }
  }
  useEffect(() => { refresh(); }, []);
  useEffect(() => {
    if (!image) { setPreviewUrl(null); return; }
    const url = URL.createObjectURL(image); setPreviewUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [image]);
  function open(next: Dialog, material: Material | null = null) {
    setSelected(material); setDialog(next); setError(""); setImage(null);
    setName(material?.name ?? ""); setUnit(material?.unit ?? ""); setCategory(material?.category ?? "");
    setBudgetCode(material?.budget_code ?? ""); setDescription(material?.description ?? "");
    setThreshold(material?.low_stock_threshold ?? 5); setActive(material?.active ?? true); setQuantity(0); setReason("");
  }
  async function save(event: React.FormEvent) {
    event.preventDefault(); setBusy(true); setError("");
    try {
      if (dialog === "add") await http("/admin/materials", { method: "POST", body: JSON.stringify({ name, category, budgetCode, unit, description, initialStock: 0, lowStockThreshold: threshold }) });
      if (dialog === "edit" && selected) await http(`/admin/materials/${selected.id}`, { method: "PUT", body: JSON.stringify({ name, category: category || null, budgetCode, unit, description, active, lowStockThreshold: threshold }) });
      if (dialog === "stock" && selected) await http(`/admin/materials/${selected.id}/stock-adjustments`, { method: "POST", body: JSON.stringify({ type: quantity > 0 && !reason.trim() ? "RESTOCK" : "ADJUSTMENT", quantityChange: quantity, reason }) });
      if (dialog === "image" && selected && image) {
        if (image.size > 5 * 1024 * 1024) throw Error("Image must be at most 5 MB.");
        const data = new FormData(); data.append("image", image);
        await http(`/admin/materials/${selected.id}/image`, { method: "POST", body: data });
      }
      setDialog(null); setImage(null); await refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Inventory change failed."); }
    finally { setBusy(false); }
  }
  async function removeImage() {
    if (!selected) return;
    setBusy(true); setError("");
    try { await http(`/admin/materials/${selected.id}/image`, { method: "DELETE" }); setDialog(null); await refresh(); }
    catch (failure) { setError(failure instanceof Error ? failure.message : "Image could not be removed."); }
    finally { setBusy(false); }
  }
  function stockStatus(row: Material) {
    return !row.active ? "Inactive" : row.stock_quantity === 0 ? "Out of stock" : row.stock_quantity <= row.low_stock_threshold ? "Low stock" : "In stock";
  }
  const filtered = rows.filter((row) => (categoryFilter === "All" || row.category === categoryFilter)
    && (statusFilter === "All" || stockStatus(row) === statusFilter)
    && row.name.toLowerCase().includes(search.toLowerCase()));
  const visible = filtered.slice(page * 20, (page + 1) * 20);
  return <main><PageHeading title="Inventory Management" description="Manage materials, stock and reorder thresholds." action={<button onClick={() => open("add")} className="btn btn-primary">Add material</button>} />
    <div className="panel mb-5 grid gap-3 p-4 sm:grid-cols-2 xl:grid-cols-[minmax(220px,1fr)_190px_190px]"><label className="text-sm font-bold text-brand-900">Search materials<div className="relative mt-2"><Search size={17} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted" /><input className="field field-icon-left" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Material name" /></div></label><label className="text-sm font-bold text-brand-900">Category<select className="field mt-2" value={categoryFilter} onChange={(event) => { setCategoryFilter(event.target.value); setPage(0); }}>{["All", ...categories].map((value) => <option key={value}>{value}</option>)}</select></label><label className="text-sm font-bold text-brand-900">Status<select className="field mt-2" value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPage(0); }}>{["All", "In stock", "Low stock", "Out of stock", "Inactive"].map((value) => <option key={value}>{value}</option>)}</select></label></div>
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div className="panel overflow-x-auto"><table className="data-table min-w-[850px]"><thead><tr><th>Material</th><th>Category</th><th>Unit</th><th>Stock</th><th>Low stock at</th><th>Status</th><th>Actions</th></tr></thead><tbody>{visible.map((row) => {
      const status = stockStatus(row);
      return <tr key={row.id}><td><div className="flex items-center gap-3">{row.image_filename ? <Image unoptimized src={`/api/admin/materials/${row.id}/image?v=${encodeURIComponent(row.image_filename)}`} alt={row.name} width={48} height={48} className="size-12 rounded-md object-contain" /> : <span className="grid size-12 place-items-center rounded-md bg-brand-50 text-brand-700"><ImageIcon size={20} /></span>}<div><strong className="text-brand-900">{row.name}</strong>{row.description && <p className="text-xs text-muted">{row.description}</p>}</div></div></td><td>{row.category || "Unclassified"}</td><td>{row.unit}</td><td>{row.stock_quantity}</td><td>{row.low_stock_threshold}</td><td><StatusBadge status={status} /></td><td><div className="flex flex-wrap gap-3 text-sm"><button className="font-semibold text-brand-700" onClick={() => open("edit", row)}>Edit</button><button className="font-semibold text-brand-700" onClick={() => open("image", row)}>Image</button><button className="font-semibold text-brand-700" onClick={() => open("stock", row)}>Change stock</button></div></td></tr>;
    })}</tbody></table>{!visible.length && !error && <EmptyState>No materials found.</EmptyState>}</div>
    <div className="mt-5 flex items-center gap-3"><button className="btn btn-secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button><span className="text-sm text-muted">Page {page + 1} of {Math.max(1, Math.ceil(filtered.length / 20))}</span><button className="btn btn-secondary" disabled={(page + 1) * 20 >= filtered.length} onClick={() => setPage(page + 1)}>Next</button></div>
    {dialog && <div className="fixed inset-0 z-50 grid place-items-center bg-[#012b40]/65 p-4"><form onSubmit={save} role="dialog" aria-modal="true" aria-labelledby="inventory-dialog-title" className="panel max-h-[90vh] w-full max-w-lg space-y-4 overflow-y-auto p-6"><h2 id="inventory-dialog-title" className="text-xl font-bold text-brand-900">{dialog === "add" ? "Add material" : dialog === "edit" ? `Edit · ${selected?.name}` : dialog === "image" ? `Material image · ${selected?.name}` : `Change stock · ${selected?.name}`}</h2>
      {(dialog === "add" || dialog === "edit") && <><label className="block text-sm font-bold">Material name<input className="field mt-2" required maxLength={255} value={name} onChange={(event) => setName(event.target.value)} /></label><div className="grid gap-3 sm:grid-cols-2"><label className="text-sm font-bold">Category<select className="field mt-2" required={dialog === "add"} value={category} onChange={(event) => setCategory(event.target.value)}><option value="">Unclassified</option>{categories.map((value) => <option key={value}>{value}</option>)}</select></label><label className="text-sm font-bold">Unit<input className="field mt-2" required maxLength={100} value={unit} onChange={(event) => setUnit(event.target.value)} /></label></div><label className="block text-sm font-bold">Budget code<input className="field mt-2" maxLength={40} value={budgetCode} onChange={(event) => setBudgetCode(event.target.value)} /></label><label className="block text-sm font-bold">Description (optional)<textarea className="field mt-2" maxLength={500} value={description} onChange={(event) => setDescription(event.target.value)} /></label><label className="block text-sm font-bold">Reorder level<input className="field mt-2" type="number" min="0" step="1" required value={threshold} onChange={(event) => setThreshold(Number(event.target.value))} /></label>{dialog === "edit" && <label className="flex items-center gap-2 text-sm font-bold"><input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} />Active</label>}</>}
      {dialog === "stock" && <><div className="rounded-lg bg-brand-50 p-4 text-sm"><p>Material: <strong>{selected?.name}</strong></p><p className="mt-1">Current stock: <strong>{selected?.stock_quantity} {selected?.unit}</strong></p></div><label className="block text-sm font-bold">Change in stock (negative to reduce)<input className="field mt-2" type="number" min={-selected!.stock_quantity} step="1" required value={quantity} onChange={(event) => setQuantity(Number(event.target.value))} /></label><p className="rounded-lg bg-emerald-50 p-3 text-sm font-semibold text-emerald-800">New stock: {(selected?.stock_quantity ?? 0) + quantity} {selected?.unit}</p><label className="block text-sm font-bold">Reason {quantity < 0 && <span className="text-red-700">*</span>}<textarea className="field mt-2 min-h-24" maxLength={500} required={quantity < 0} value={reason} onChange={(event) => setReason(event.target.value)} /></label></>}
      {dialog === "image" && <><p className="text-sm text-muted">JPG, PNG or WebP, up to 5 MB.</p><label className="block text-sm font-bold">Choose image<input className="field mt-2" type="file" accept="image/jpeg,image/png,image/webp" onChange={(event) => setImage(event.target.files?.[0] ?? null)} /></label>{previewUrl && <Image unoptimized src={previewUrl} alt="New image preview" width={180} height={180} className="h-36 w-36 rounded-lg object-contain" />}{selected?.image_filename && <button type="button" disabled={busy} onClick={removeImage} className="text-sm font-semibold text-red-700 underline">Remove current image</button>}</>}
      <div className="flex justify-end gap-3 pt-2"><button type="button" className="btn btn-secondary" onClick={() => { setDialog(null); setImage(null); }}>Cancel</button><button disabled={busy || (dialog === "stock" && (quantity === 0 || quantity < 0 && !reason.trim())) || (dialog === "image" && !image)} className="btn btn-primary">{busy ? "Saving…" : "Save"}</button></div></form></div>}
  </main>;
}
