import Link from "next/link";
import { Archive, ArrowUpRight, CalendarCheck, Copy, Package, ShieldCheck } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { strings } from "@/lib/strings";

const icons = [Package, CalendarCheck, Archive, Copy];

export default function Home() {
  return <main className="min-h-screen px-5 py-12 sm:px-8 sm:py-16">
    <Link href="/admin/login" aria-label={strings.admin} title={strings.admin} className="absolute right-5 top-5 grid size-11 place-items-center rounded-lg border border-line bg-white text-brand-900 hover:bg-brand-50 sm:right-8 sm:top-8"><ShieldCheck size={20} aria-hidden="true" /></Link>
    <div className="mx-auto max-w-5xl pt-10 sm:pt-14">
      <BrandLogo />
      <div className="mb-10 mt-14 max-w-2xl sm:mb-12">
        <h1 className="text-3xl font-semibold tracking-tight text-brand-900 sm:text-4xl">{strings.homeTitle}</h1>
        <p className="mt-4 text-base text-muted sm:text-lg">{strings.homeDescription}</p>
      </div>
      <div className="grid gap-4 sm:grid-cols-2 sm:gap-5">
        {strings.services.map((service, index) => {
          const Icon = icons[index];
          const inner = <><span className="flex items-start justify-between gap-3"><span className={`grid size-12 place-items-center rounded-xl ${service.active ? "bg-brand-100 text-brand-700" : "bg-slate-100 text-slate-500"}`}><Icon size={23} strokeWidth={1.8} aria-hidden="true" /></span>{service.active ? <ArrowUpRight size={20} className="text-brand-700" aria-hidden="true" /> : <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">{strings.comingSoon}</span>}</span><span className="mt-6 block text-lg font-semibold text-ink">{service.title}</span><span className="mt-1 block text-sm text-muted">{service.description}</span></>;
          const styles = `block min-h-52 rounded-xl border bg-white p-6 shadow-[0_2px_12px_rgba(11,42,91,0.04)] ${service.active ? "border-line hover:border-brand-600 hover:shadow-[0_5px_20px_rgba(11,42,91,0.09)]" : "border-line opacity-75"}`;
          return service.active ? <Link className={styles} href={service.href} key={service.title}>{inner}</Link> : <div className={styles} aria-disabled="true" key={service.title}>{inner}</div>;
        })}
      </div>
    </div>
  </main>;
}
