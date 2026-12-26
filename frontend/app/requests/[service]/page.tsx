"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { ArrowLeft, ChevronDown } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { RequesterProfile } from "@/components/common/ui";
import { currentUser, signOut, type Account } from "@/features/auth/api";
import { getForm, isServiceCode, submitServiceRequest, type Answer, type FormField, type ServiceForm } from "@/features/services/api";
import { ApiError } from "@/lib/http";

export default function ServiceRequestPage() {
  const params = useParams<{ service: string }>();
  const router = useRouter();
  const code = params.service;
  const [user, setUser] = useState<Account | null>(null);
  const [form, setForm] = useState<ServiceForm | null>(null);
  const [answers, setAnswers] = useState<Record<string, Answer>>({});
  const [expanded, setExpanded] = useState<Record<string, boolean>>({});
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!isServiceCode(code)) { setLoading(false); return; }
    Promise.all([currentUser(), getForm(code)]).then(([account, definition]) => { if (account.mustChangePassword) { router.replace("/account"); return; } setUser(account); setForm(definition); })
      .catch((failure) => {
        if (failure instanceof ApiError && failure.status === 401)
          router.replace(`/login?redirect=${encodeURIComponent(`/requests/${code}`)}`);
        else setError("This request form could not be loaded. Please try again.");
      }).finally(() => setLoading(false));
  }, [code, router]);

  if (!isServiceCode(code)) return <main className="mx-auto max-w-xl p-8"><h1 className="page-title">Service not found</h1><Link href="/" className="btn btn-secondary mt-5">Back to homepage</Link></main>;
  if (loading) return <main className="mx-auto max-w-4xl px-5 py-12" role="status">Loading request form…</main>;
  if (!form || !user) return <main className="mx-auto max-w-4xl px-5 py-12"><p role="alert">{error || "Sign in to open this form."}</p><Link href="/" className="btn btn-secondary mt-5">Back to homepage</Link></main>;

  function visible(field: FormField) {
    if (!field.visibleWhenKey) return true;
    const value = answers[field.visibleWhenKey];
    return value === field.visibleWhenValue || Array.isArray(value) && value.includes(field.visibleWhenValue!);
  }
  function set(key: string, value: Answer) { setAnswers((current) => ({ ...current, [key]: value })); }
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form || !isServiceCode(code)) return;
    setError(""); setBusy(true);
    const active: Record<string, Answer> = {};
    for (const section of form.sections) {
      if (section.showFor && !section.showFor.includes(String(answers.requestType ?? ""))) continue;
      if (section.optional && !expanded[section.title]) continue;
      for (const field of section.fields) {
        if (field.type === "identity" || field.type === "emailIdentity" || !visible(field)) continue;
        const value = answers[field.key];
        if (value !== undefined && value !== "" && !(Array.isArray(value) && !value.length)) active[field.key] = value;
      }
    }
    try {
      const created = await submitServiceRequest(code, active);
      router.push(`/requests/${code}/success?reference=${encodeURIComponent(created.reference)}`);
    } catch (failure) {
      setError(failure instanceof ApiError ? failure.message : "Request could not be submitted. Please try again.");
      setBusy(false);
    }
  }

  function control(field: FormField) {
    const value = answers[field.key] ?? "";
    const common = { id: field.key, name: field.key, required: field.required, disabled: busy };
    if (field.type === "identity") return <RequesterProfile name={user!.fullName} email={user!.email} />;
    if (field.type === "emailIdentity") return <input id={field.key} className="field mt-2" value={user!.email} readOnly />;
    if (field.type === "textarea") return <textarea {...common} className="field mt-2 min-h-28" maxLength={10000} value={String(value)} onChange={(event) => set(field.key, event.target.value)} />;
    if (field.type === "select") return <select {...common} className="field mt-2" value={String(value)} onChange={(event) => set(field.key, event.target.value)}><option value="">Select an option</option>{field.options?.map((option) => <option key={option}>{option}</option>)}</select>;
    if (field.type === "radio") return <div className="mt-3 space-y-2">{field.options?.map((option) => <label key={option} className="flex items-start gap-3 rounded-lg border border-line p-3 text-sm"><input type="radio" name={field.key} required={field.required} checked={value === option} disabled={busy} onChange={() => set(field.key, option)} className="mt-1" /><span>{option}</span></label>)}</div>;
    if (field.type === "checkboxes") return <div className="mt-3 space-y-2">{field.options?.map((option) => <label key={option} className="flex items-start gap-3 rounded-lg border border-line p-3 text-sm"><input type="checkbox" checked={Array.isArray(value) && value.includes(option)} disabled={busy} onChange={(event) => { const list = Array.isArray(value) ? value : []; set(field.key, event.target.checked ? [...list, option] : list.filter((entry) => entry !== option)); }} className="mt-1" /><span>{option}</span></label>)}</div>;
    return <input {...common} className="field mt-2" type={field.type} min={field.type === "number" ? ["oneSidedPapers", "twoSidedPapers"].includes(field.key) ? 0 : 1 : undefined} step={field.type === "number" ? 1 : undefined} maxLength={field.type === "text" ? 10000 : undefined} value={String(value)} onChange={(event) => set(field.key, event.target.value)} />;
  }

  return <main className="mx-auto max-w-5xl px-4 py-8 sm:px-8">
    <header className="flex items-center justify-between gap-4 border-b border-line pb-5"><BrandLogo linked /><div className="flex items-center gap-4"><Link href="/account" className="text-sm font-semibold text-brand-700">My Account</Link><button className="text-sm font-semibold text-brand-700" onClick={() => signOut().then(() => router.replace("/"))}>Sign out</button></div></header>
    <Link href="/" className="mt-7 inline-flex items-center gap-2 text-sm font-semibold text-brand-700"><ArrowLeft size={16} />Request services</Link>
    <div className="mt-6 text-center"><h1 className="page-title">{form.title}</h1>{form.description && <p className="mx-auto mt-3 max-w-3xl text-sm text-muted">{form.description}</p>}</div>
    <form onSubmit={submit} className="panel mt-7 space-y-6 p-5 sm:p-8">
      {form.sections.map((section) => {
        if (section.showFor && !section.showFor.includes(String(answers.requestType ?? ""))) return null;
        const open = !section.optional || Boolean(expanded[section.title]);
        return <section key={section.title} className="rounded-xl border border-line bg-white p-4 sm:p-6"><div className="flex items-start justify-between gap-3"><div><h2 className="text-lg font-bold text-brand-900">{section.title}</h2>{section.description && <p className="mt-1 text-sm text-muted">{section.description}</p>}</div>{section.optional && <button type="button" aria-expanded={open} onClick={() => setExpanded((current) => ({ ...current, [section.title]: !open }))} className="btn btn-secondary shrink-0 text-sm">{open ? "Skip" : "Add details"}<ChevronDown size={16} className={open ? "rotate-180" : ""} /></button>}</div>
          {open && <div className="mt-5 grid gap-5 sm:grid-cols-2">{section.fields.filter(visible).map((field) => <div key={field.key} className={field.type === "textarea" || field.type === "radio" || field.type === "checkboxes" || field.type === "identity" ? "sm:col-span-2" : ""}><label htmlFor={field.type === "radio" || field.type === "checkboxes" ? undefined : field.key} className="block text-sm font-semibold text-brand-900">{field.label}{field.required && field.type !== "identity" && field.type !== "emailIdentity" && <span className="ml-1 text-red-700">*</span>}</label>{control(field)}</div>)}</div>}
        </section>;
      })}
      {code === "copying" && <div className="rounded-xl bg-brand-50 p-4 text-sm text-brand-900"><strong>Proposed copying totals</strong><p>Copied sheets: {Number(answers.oneSidedPapers || 0) + Number(answers.twoSidedPapers || 0)} · Printed sides: {Number(answers.oneSidedPapers || 0) + Number(answers.twoSidedPapers || 0) * 2}</p><p className="mt-1 text-muted">These estimates do not deduct inventory.</p></div>}
      {error && <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
      <div className="flex justify-end"><button type="submit" disabled={busy} className="btn btn-primary w-full sm:w-auto sm:min-w-48">{busy ? "Submitting…" : "Submit request"}</button></div>
    </form>
  </main>;
}
