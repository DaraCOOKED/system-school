"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, Plus, Trash2 } from "lucide-react";
import { RequesterProfile } from "@/components/common/ui";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";
import { listMaterials, type Material } from "@/features/materials/api";
import { submitRequest } from "@/features/requests/api";
import { ApiError } from "@/lib/http";

const fieldClass = "field mt-2";
type Line = { materialId: string; quantity: string };

export default function MaterialRequestPage() {
  const router = useRouter();
  const [user, setUser] = useState<Account | null>(null);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [lines, setLines] = useState<Line[]>([{ materialId: "", quantity: "1" }]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [department, setDepartment] = useState("");

  useEffect(() => {
    currentUser().then(async (account) => {
      setUser(account);
      setMaterials(await listMaterials());
    }).catch((failure) => {
      if (failure instanceof ApiError && failure.status === 401)
        router.replace("/login?redirect=%2Frequests%2Fmaterial");
      else setError("Inventory is unavailable. Check the backend and try again.");
    }).finally(() => setLoading(false));
  }, [router]);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    setError("");
    setBusy(true);
    try {
      const position = String(values.get("position") ?? "").trim();
      const selectedDepartment = String(values.get("department") ?? "");
      const otherDepartment = String(values.get("otherDepartment") ?? "").trim();
      if (!position) throw Error("Enter your position or subject taught.");
      if (!selectedDepartment) throw Error("Select your section or department.");
      if (selectedDepartment === "Other" && !otherDepartment) throw Error("Please specify your department.");
      const fresh = await listMaterials();
      setMaterials(fresh);
      const ids = lines.map((line) => Number(line.materialId));
      if (ids.some((id) => !id) || new Set(ids).size !== ids.length) throw Error("Choose a different material for each line.");
      const items = lines.map((line) => ({ materialId: Number(line.materialId), quantity: Number(line.quantity) }));
      if (items.some(({ materialId, quantity }) => !Number.isInteger(quantity) || quantity < 1 || quantity > (fresh.find((material) => material.id === materialId)?.stockQuantity ?? 0))) throw Error("Check each quantity against the current stock.");
      const result = await submitRequest({
        position, department: selectedDepartment,
        otherDepartment, otherRemarks: String(values.get("otherRemarks") ?? ""), items,
      });
      router.push(`/requests/material/success?reference=${encodeURIComponent(result.reference)}`);
    } catch (failure) {
      if (failure instanceof ApiError && failure.fields) {
        setError(Object.entries(failure.fields).map(([field, message]) => `${field}: ${message}`).join(" "));
      } else {
        setError(failure instanceof Error ? failure.message : "Request could not be submitted.");
      }
      setBusy(false);
    }
  }

  function updateLine(index: number, next: Partial<Line>) {
    setLines((current) => current.map((line, position) => position === index ? { ...line, ...next } : line));
  }

  if (loading) return <main className="mx-auto max-w-3xl px-5 py-12" role="status">Loading request form…</main>;
  return <main className="mx-auto max-w-5xl px-4 py-8 sm:px-8">
    <header className="flex items-center justify-between gap-4 border-b border-line pb-5"><BrandLogo linked /><button className="text-sm font-medium text-brand-700 hover:underline" onClick={() => signOut().then(() => router.replace("/"))}>Sign out</button></header>
    <Link href="/" className="mt-8 inline-flex items-center gap-2 text-sm text-brand-700 hover:underline"><ArrowLeft size={16} aria-hidden="true" />Request services</Link>
    <h1 className="page-title mt-7">Material Request</h1>
    <p className="mt-2 text-muted">Request materials from the School of Business administration office.</p>
    <form noValidate onSubmit={submit} className="panel mt-8 space-y-7 p-5 sm:p-8">
      <section><h2 className="mb-4 text-xl font-semibold text-brand-900">Requester information</h2>{user && <RequesterProfile name={user.fullName} email={user.email} />}</section>
      <section className="space-y-5 border-t border-line pt-6"><h2 className="text-xl font-semibold text-brand-900">Work Information</h2>
        <div><label className="block font-medium" htmlFor="position">Position / Subject taught <span className="text-red-700">*</span></label><input id="position" name="position" className={fieldClass} required maxLength={100} placeholder="e.g. English Teacher, IT Teacher, Admin Staff." /></div>
        <div><label className="block font-medium" htmlFor="department">Section / Department <span className="text-red-700">*</span></label><select id="department" name="department" className={fieldClass} required value={department} onChange={(event) => setDepartment(event.target.value)}><option value="">Select your department</option><option>School of Business (SoB)</option><option>Foundation Studies (FS)</option><option>Other</option></select></div>
        {department === "Other" && <div><label className="block font-medium" htmlFor="other-department">Please specify your department. <span className="text-red-700">*</span></label><input id="other-department" name="otherDepartment" className={fieldClass} required maxLength={100} placeholder="Enter your department name." /></div>}
      </section>
      <section className="space-y-4 border-t border-line pt-6"><h2 className="text-xl font-semibold text-brand-900">Materials</h2><p className="text-sm text-muted">Material Request; you can write in Khmer Language or in English.</p>
        {lines.map((line, index) => {
          const selected = materials.find((material) => String(material.id) === line.materialId);
          return <div key={index} className="grid gap-3 rounded-lg border border-line p-4 sm:grid-cols-[1fr_120px_44px]"><div><label className="font-medium" htmlFor={`material-${index}`}>Material {index + 1}</label><select id={`material-${index}`} required value={line.materialId} onFocus={() => listMaterials().then(setMaterials)} onChange={(event) => updateLine(index, { materialId: event.target.value })} className={fieldClass}><option value="">Select a material</option>{materials.map((material) => <option key={material.id} value={material.id} disabled={material.stockQuantity === 0 || lines.some((other, otherIndex) => otherIndex !== index && other.materialId === String(material.id))}>{material.name} · {material.unit} · {material.stockQuantity} in stock</option>)}</select>{selected && <p className="mt-1 text-xs text-muted">{selected.stockQuantity} {selected.unit} available</p>}</div><div><label className="font-medium" htmlFor={`quantity-${index}`}>Quantity</label><input id={`quantity-${index}`} className={fieldClass} type="number" min="1" step="1" required value={line.quantity} onChange={(event) => updateLine(index, { quantity: event.target.value })} /></div><button type="button" aria-label={`Remove material ${index + 1}`} disabled={lines.length === 1} onClick={() => setLines((current) => current.filter((_, position) => position !== index))} className="mt-8 grid size-11 place-items-center rounded-lg border border-line text-red-700 disabled:opacity-40"><Trash2 size={18} /></button></div>;
        })}
        <button type="button" disabled={lines.length >= 20} onClick={() => setLines((current) => [...current, { materialId: "", quantity: "1" }])} className="inline-flex min-h-11 items-center gap-2 rounded-lg border border-brand-600 px-4 font-medium text-brand-700 hover:bg-brand-50 disabled:opacity-50"><Plus size={17} />Add another material</button>
      </section>
      <section className="border-t border-line pt-6"><label className="block font-medium" htmlFor="remarks">Other remarks; if you have.</label><input id="remarks" name="otherRemarks" className={fieldClass} /></section>
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      <button type="submit" disabled={busy || !user} className="btn btn-primary w-full sm:w-auto">{busy ? "Submitting…" : "Submit request"}</button>
    </form>
  </main>;
}
