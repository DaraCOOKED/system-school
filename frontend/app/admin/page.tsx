"use client";

import Link from "next/link";
import { Archive, ArrowRight, CalendarDays, Copy, Package } from "lucide-react";
import { useEffect, useState } from "react";
import { PageHeading, StatusBadge } from "@/components/common/ui";
import { http } from "@/lib/http";

const services = [
  { title: "Material Request", detail: "Manage requests and inventory", icon: Package, href: "/admin/material-overview", active: true },
  { title: "Event Support", detail: "Support for School of Business events", icon: CalendarDays, active: false },
  { title: "Archived File Request", detail: "Access to archived records", icon: Archive, active: false },
  { title: "Copying Request", detail: "Document copying services", icon: Copy, active: false },
];

export default function AdminPage() {
  const [counts, setCounts] = useState<{ pending: number; delayed: number } | null>(null);
  useEffect(() => { http<{ pending: number; delayed: number }>("/admin/dashboard/summary").then(setCounts).catch(() => setCounts(null)); }, []);
  return <main><PageHeading title="Dashboard" description="Manage School of Business request services." /><h2 className="mb-4 text-lg font-bold text-brand-900">Request services</h2><div className="grid gap-4 md:grid-cols-2">{services.map(({ title, detail, icon: Icon, href, active }) => <div key={title} className={`panel panel-pad flex min-h-44 flex-col justify-between ${active ? "border-[#f58220]" : ""}`}><div className="flex items-start gap-4"><span className={`grid size-12 shrink-0 place-items-center rounded-xl ${active ? "bg-orange-50 text-[#b45100]" : "bg-brand-50 text-brand-700"}`}><Icon size={25} /></span><div><h3 className="font-bold text-brand-900">{title}</h3><p className="mt-1 text-sm text-muted">{detail}</p></div></div><div className="mt-6 flex items-center justify-between">{active ? <Link href={href!} className="btn btn-primary">Open service<ArrowRight size={16} /></Link> : <StatusBadge status="Coming soon" />}{active && counts && <span className="text-sm font-semibold text-[#a94e00]">{counts.pending} pending · {counts.delayed} delayed</span>}</div></div>)}</div></main>;
}
