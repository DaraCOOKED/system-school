import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { isServiceCode } from "@/features/services/api";

export default async function ServiceSuccessPage({ params, searchParams }: {
  params: Promise<{ service: string }>;
  searchParams: Promise<{ reference?: string }>;
}) {
  const { service } = await params;
  const { reference } = await searchParams;
  if (!isServiceCode(service)) return <main className="p-8">Service not found.</main>;
  return <main className="min-h-screen px-4 py-8 sm:px-8"><div className="mx-auto max-w-5xl"><BrandLogo linked /><section className="panel mx-auto mt-14 max-w-lg p-7 text-center sm:mt-20 sm:p-10"><span className="mx-auto grid size-20 place-items-center rounded-full bg-emerald-50 text-emerald-700"><CheckCircle2 size={48} /></span><h1 className="page-title mt-6">Request submitted</h1><p className="mt-3 text-muted">Your request has been submitted for review. You will receive an email when an administrator makes a decision.</p><div className="mt-7 rounded-xl border border-line bg-brand-50 p-4 text-left"><span className="block text-xs font-bold uppercase tracking-wide text-muted">Request reference</span><strong className="mt-1 block text-xl text-brand-900">{reference ?? "—"}</strong><span className="mt-2 inline-block rounded-full bg-orange-50 px-3 py-1 text-xs font-bold text-amber-900">Pending review</span></div><Link className="btn btn-primary mt-7 w-full" href="/">Back to homepage</Link></section></div></main>;
}
