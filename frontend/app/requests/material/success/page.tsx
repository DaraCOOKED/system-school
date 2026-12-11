import Link from "next/link";
import { CheckCircle2 } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";

export default async function SuccessPage({ searchParams }: { searchParams: Promise<{ reference?: string }> }) {
  const { reference } = await searchParams;
  return <main className="mx-auto max-w-xl px-5 py-12"><BrandLogo linked /><div className="mt-12 rounded-xl border border-line bg-white p-8"><CheckCircle2 size={40} className="text-emerald-700" /><h1 className="mt-5 text-2xl font-semibold text-brand-900">Request submitted</h1><p className="mt-3 text-muted">Reference {reference ?? "—"}</p><p className="mt-2 text-muted">You will receive an email after the administrator approves or rejects your request.</p><Link href="/" className="mt-7 inline-block font-medium text-brand-700 hover:underline">Back to services</Link></div></main>;
}
