import Link from "next/link";
import { ArrowLeft, Info } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";

const fieldClass = "mt-2 block min-h-11 w-full rounded-lg border border-line bg-white px-3 text-ink focus:border-brand-600";

export default function MaterialRequestPage() {
  return <main className="mx-auto max-w-3xl px-5 py-8 sm:px-8">
    <header className="flex items-center justify-between gap-4 border-b border-line pb-6"><BrandLogo linked /><Link className="text-sm font-medium text-brand-700 hover:underline" href="/login?redirect=%2Frequests%2Fmaterial">Sign in</Link></header>
    <Link href="/" className="mt-8 inline-flex items-center gap-2 text-sm text-brand-700 hover:underline"><ArrowLeft size={16} aria-hidden="true" />Request services</Link>
    <h1 className="mt-7 text-3xl font-semibold tracking-tight text-brand-900">Material Request</h1>
    <p className="mt-2 text-muted">Request materials from the School of Business administration office.</p>
    <div className="mt-9 space-y-7 rounded-xl border border-line bg-white p-6 shadow-sm sm:p-8">
      <section><h2 className="text-xl font-semibold text-brand-900">Requester</h2><p className="mt-2 text-sm text-muted">Requestor&apos;s name and email will come from your signed-in account.</p></section>
      <section className="space-y-5 border-t border-line pt-6"><h2 className="text-xl font-semibold text-brand-900">Original form questions</h2>
        <div><label className="block font-medium" htmlFor="you-are">You are: <span className="text-red-700">*</span></label><select id="you-are" className={fieldClass} disabled><option>Options pending confirmation</option></select></div>
        <div><label className="block font-medium" htmlFor="student-class">If you are a student, Please write your class.</label><input id="student-class" className={fieldClass} disabled /></div>
        <div><label className="block font-medium" htmlFor="section">Your section (SoB or FS, or Any department) <span className="text-red-700">*</span></label><select id="section" className={fieldClass} disabled><option>Options pending confirmation</option></select></div>
      </section>
      <section className="border-t border-line pt-6"><h2 className="text-xl font-semibold text-brand-900">Materials</h2><p className="mt-2 text-sm text-muted">Material Request; you can write in Khmer Language or in English. Select materials and quantities from inventory after sign in.</p></section>
      <section className="border-t border-line pt-6"><label className="block font-medium" htmlFor="remarks">Other remarks; if you have.</label><input id="remarks" className={fieldClass} disabled /></section>
      <div className="flex gap-3 rounded-lg border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900"><Info size={20} className="shrink-0" aria-hidden="true" /><p>The original form&apos;s dropdown options are pending confirmation. Submission will be available after those options and the secure request flow are connected.</p></div>
    </div>
  </main>;
}
