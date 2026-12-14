"use client";

import { useMemo, useState } from "react";
import Image from "next/image";
import { ImageIcon, Search } from "lucide-react";
import type { Material } from "./api";

export type SelectedMaterial = { materialId: string; quantity: string };
const PAGE_SIZE = 12;

function Thumbnail({ material }: { material: Material }) {
  const [failed, setFailed] = useState(false);
  return <div className="grid h-24 w-24 shrink-0 place-items-center overflow-hidden rounded-lg bg-brand-50 text-brand-700">
    {material.imageUrl && !failed ? <Image unoptimized src={material.imageUrl} alt={material.name} width={96} height={96} className="h-full w-full object-contain" onError={() => setFailed(true)} /> : <ImageIcon aria-label="No image available" size={28} />}
  </div>;
}

export function MaterialPicker({ materials, selected, onChange }: {
  materials: Material[]; selected: SelectedMaterial[]; onChange: (next: SelectedMaterial[]) => void;
}) {
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("All");
  const [page, setPage] = useState(0);
  const matches = useMemo(() => materials.filter((material) =>
    (category === "All" || material.category === category) && material.name.toLowerCase().includes(query.trim().toLowerCase())
  ), [materials, category, query]);
  const pageCount = Math.max(1, Math.ceil(matches.length / PAGE_SIZE));
  const visible = matches.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);
  const selectedIds = new Set(selected.map((item) => item.materialId));
  function toggle(material: Material) {
    const id = String(material.id);
    onChange(selectedIds.has(id) ? selected.filter((item) => item.materialId !== id)
      : selected.length < 20 ? [...selected, { materialId: id, quantity: "1" }] : selected);
  }
  function quantity(id: string, value: string) {
    onChange(selected.map((item) => item.materialId === id ? { ...item, quantity: value } : item));
  }
  return <div className="space-y-5">
    <div className="grid gap-3 sm:grid-cols-[1fr_180px]">
      <label className="text-sm font-semibold">Search materials<div className="relative mt-2"><Search size={17} aria-hidden="true" className="absolute left-3 top-3 text-muted" /><input className="field pl-10" value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} placeholder="Material name" /></div></label>
      <label className="text-sm font-semibold">Category<select className="field mt-2" value={category} onChange={(event) => { setCategory(event.target.value); setPage(0); }}>{["All", "Hygiene", "Office", "Study"].map((value) => <option key={value}>{value}</option>)}</select></label>
    </div>
    <p className="text-sm text-muted" role="status">{matches.length} materials found · {selected.length} of 20 selected</p>
    {visible.length ? <div className="grid gap-3 sm:grid-cols-2">{visible.map((material) => {
      const picked = selected.find((item) => item.materialId === String(material.id));
      return <article key={material.id} className="flex gap-3 rounded-lg border border-line p-3">
        <Thumbnail material={material} />
        <div className="min-w-0 flex-1"><h3 className="font-semibold text-brand-900">{material.name}</h3>{material.description && <p className="mt-1 text-sm text-muted">{material.description}</p>}
          <p className="mt-1 text-xs text-muted">Unit: {material.unit}</p>
          <button type="button" aria-pressed={Boolean(picked)} disabled={!picked && selected.length >= 20} onClick={() => toggle(material)} className="mt-2 rounded-md border border-brand-600 px-3 py-1.5 text-sm font-semibold text-brand-700 disabled:opacity-50">{picked ? "Remove" : "Select"}</button>
          {picked && <label className="mt-2 block text-sm font-medium">Quantity<input aria-label={`Quantity for ${material.name}`} className="field mt-1" type="number" min="1" step="1" value={picked.quantity} onChange={(event) => quantity(String(material.id), event.target.value)} /></label>}
        </div></article>;
    })}</div> : <p className="rounded-lg border border-line p-5 text-sm text-muted">No materials match this search.</p>}
    <div className="flex items-center gap-3"><button type="button" className="btn btn-secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button><span className="text-sm text-muted">Page {page + 1} of {pageCount}</span><button type="button" className="btn btn-secondary" disabled={page + 1 >= pageCount} onClick={() => setPage(page + 1)}>Next</button></div>
    <section className="rounded-lg bg-brand-50 p-4" aria-label="Selected materials"><h3 className="font-semibold text-brand-900">Selected materials</h3>{selected.length ? <ul className="mt-2 space-y-2 text-sm">{selected.map((item) => { const material = materials.find((row) => String(row.id) === item.materialId); return <li key={item.materialId} className="flex items-center justify-between gap-3"><span>{material?.name ?? "Material"} · {item.quantity || "—"} {material?.unit ?? ""}</span><button type="button" className="text-red-700 underline" onClick={() => onChange(selected.filter((row) => row.materialId !== item.materialId))}>Remove</button></li>; })}</ul> : <p className="mt-2 text-sm text-muted">No materials selected yet.</p>}</section>
  </div>;
}
