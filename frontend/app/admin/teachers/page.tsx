"use client";

import { useEffect, useState } from "react";
import { http } from "@/lib/http";
import { EmptyState, PageHeading, StatusBadge } from "@/components/common/ui";

type Teacher = { id: number; full_name: string; email: string; active: boolean };

export default function TeachersPage() {
  const [teachers, setTeachers] = useState<Teacher[]>([]);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try { setTeachers(await http<Teacher[]>("/admin/teachers")); setError(""); }
    catch { setError("Teacher accounts could not be loaded."); }
  }
  useEffect(() => { void refresh(); }, []);

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setError("");
    try {
      await http("/admin/teachers", { method: "POST", body: JSON.stringify({ fullName: name, email, password }) });
      setName(""); setEmail(""); setPassword(""); await refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Could not create teacher."); }
    finally { setBusy(false); }
  }

  async function changeActive(teacher: Teacher) {
    setBusy(true); setError("");
    try {
      await http(`/admin/teachers/${teacher.id}`, { method: "PATCH", body: JSON.stringify({ active: !teacher.active }) });
      await refresh();
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Could not update teacher."); }
    finally { setBusy(false); }
  }

  async function reset(teacher: Teacher) {
    const nextPassword = window.prompt(`New password for ${teacher.full_name} (at least 12 characters):`);
    if (nextPassword === null) return;
    setBusy(true); setError("");
    try {
      await http(`/admin/teachers/${teacher.id}/reset-password`, { method: "POST", body: JSON.stringify({ password: nextPassword }) });
    } catch (failure) { setError(failure instanceof Error ? failure.message : "Could not reset password."); }
    finally { setBusy(false); }
  }

  return <main><PageHeading title="Teachers" description="Create accounts for authorized requesters and manage their access." />
    <form onSubmit={create} className="panel panel-pad mt-7 grid gap-3 md:grid-cols-4">
      <label className="text-sm font-medium">Full name<input required maxLength={255} value={name} onChange={(event) => setName(event.target.value)} className="field mt-1" /></label>
      <label className="text-sm font-medium">Email<input required type="email" value={email} onChange={(event) => setEmail(event.target.value)} className="field mt-1" /></label>
      <label className="text-sm font-medium">Initial password<input required type="password" minLength={12} value={password} onChange={(event) => setPassword(event.target.value)} className="field mt-1" /></label>
      <button disabled={busy} className="btn btn-primary self-end">Add teacher</button>
    </form>
    {error && <p role="alert" className="mt-4 text-red-700">{error}</p>}
    <section className="panel mt-7 overflow-x-auto"><table className="data-table min-w-[580px]"><thead ><tr><th className="p-4">Name</th><th className="p-4">Email</th><th className="p-4">Status</th><th className="p-4">Actions</th></tr></thead><tbody>{teachers.map((teacher) => <tr key={teacher.id} className="border-t border-line"><td className="p-4">{teacher.full_name}</td><td className="p-4">{teacher.email}</td><td className="p-4"><StatusBadge status={teacher.active ? "Active" : "Inactive"} /></td><td className="flex gap-3 p-4"><button disabled={busy} onClick={() => changeActive(teacher)} className="text-brand-700 underline disabled:opacity-50">{teacher.active ? "Deactivate" : "Activate"}</button><button disabled={busy} onClick={() => reset(teacher)} className="text-brand-700 underline disabled:opacity-50">Reset password</button></td></tr>)}</tbody></table>{teachers.length === 0 && !error && <EmptyState>No teachers yet.</EmptyState>}</section>
  </main>;
}
