"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { RequesterProfile } from "@/components/common/ui";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";
import { listMaterials, type Material } from "@/features/materials/api";
import { MaterialPicker, type SelectedMaterial } from "@/features/materials/material-picker";
import { submitRequest } from "@/features/requests/api";
import { ApiError } from "@/lib/http";

const fieldClass = "field mt-2";

export default function MaterialRequestPage() {
  const router = useRouter();
  const [user, setUser] = useState<Account | null>(null);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [lines, setLines] = useState<SelectedMaterial[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [department, setDepartment] = useState("");

  useEffect(() => {
    currentUser().then(async (account) => {
      if (account.mustChangePassword) { router.replace("/account"); return; }
      setUser(account);
      setMaterials(await listMaterials());
    }).catch((failure) => {
      if (failure instanceof ApiError && failure.status === 401)
        router.replace("/login?redirect=%2Frequests%2Fmaterial");
      else setError("Materials are unavailable. Check the backend and try again.");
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
      const ids = lines.map((line) => Number(line.materialId));
      if (ids.length < 1 || ids.some((id) => !id) || new Set(ids).size !== ids.length) throw Error("Choose a different material for each line.");
      const items = lines.map((line) => ({ materialId: Number(line.materialId), quantity: Number(line.quantity) }));
      if (items.some(({ quantity }) => !Number.isInteger(quantity) || quantity < 1)) throw Error("Enter a positive whole quantity for each material.");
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

  if (loading) return <main className="mx-auto max-w-3xl px-5 py-12" role="status">Loading request form…</main>;
  return <main className="mx-auto max-w-5xl px-4 py-8 sm:px-8">
    <header className="flex items-center justify-between gap-4 border-b border-line pb-5"><BrandLogo linked /><div className="flex items-center gap-4"><Link href="/account" className="text-sm font-medium text-brand-700 hover:underline">My Account</Link><button className="text-sm font-medium text-brand-700 hover:underline" onClick={() => signOut().then(() => router.replace("/"))}>Sign out</button></div></header>
    <Link href="/" className="mt-8 inline-flex items-center gap-2 text-sm text-brand-700 hover:underline"><ArrowLeft size={16} aria-hidden="true" />Request services</Link>
    <div className="mt-7 text-center"><h1 className="page-title">SoB – Material Request Form</h1><p className="mt-2 text-muted">Please complete the information below to request materials.</p></div>
    <form noValidate onSubmit={submit} className="panel mt-7 overflow-hidden">
      <div className="space-y-8 p-5 sm:p-8">
          <section><h2 className="mb-3 text-lg font-bold text-brand-900">Requester information</h2>{user && <RequesterProfile name={user.fullName} email={user.email} />}</section>
          <section className="space-y-4"><h2 className="text-lg font-bold text-brand-900">Work information</h2>
            <div><label className="block font-semibold" htmlFor="position">Position / Subject taught <span className="text-red-700">*</span></label><input id="position" name="position" className={fieldClass} required maxLength={100} placeholder="e.g. English Teacher, IT Teacher, Admin Staff." /></div>
            <div><label className="block font-semibold" htmlFor="department">Section / Department <span className="text-red-700">*</span></label><select id="department" name="department" className={fieldClass} required value={department} onChange={(event) => setDepartment(event.target.value)}><option value="">Select your department</option><option>School of Business (SoB)</option><option>Foundation Studies (FS)</option><option>Other</option></select></div>
            {department === "Other" && <div><label className="block font-semibold" htmlFor="other-department">Please specify your department. <span className="text-red-700">*</span></label><input id="other-department" name="otherDepartment" className={fieldClass} required maxLength={100} placeholder="Enter your department name." /></div>}
          </section>
          <section><label className="block font-semibold" htmlFor="remarks">Other remarks; if you have.</label><textarea id="remarks" name="otherRemarks" className={`${fieldClass} min-h-24`} /></section>
        <section className="min-w-0"><h2 className="text-lg font-bold text-brand-900">Material Request <span className="text-red-700">*</span></h2><p className="mb-4 mt-1 text-sm text-muted">Select materials and enter a whole quantity for each. You can search in Khmer or English.</p><MaterialPicker materials={materials} selected={lines} onChange={setLines} /></section>
      </div>
      {error && <p role="alert" className="mx-5 mb-5 rounded-lg bg-red-50 p-3 text-sm text-red-700 sm:mx-8">{error}</p>}
      <footer className="flex justify-end border-t border-line bg-slate-50 p-5 sm:p-8"><button type="submit" disabled={busy || !user} className="btn btn-primary w-full sm:min-w-48 sm:w-auto">{busy ? "Submitting…" : "Submit request"}</button></footer>
    </form>
  </main>;
}
