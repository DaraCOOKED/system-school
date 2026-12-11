"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Archive, Boxes, ChevronDown, ClipboardList, Copy, History, LayoutDashboard, LogOut, Menu, Package, Users, X, CalendarDays } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";

const childLinks = [
  { href: "/admin/material-overview", label: "Overview", icon: LayoutDashboard },
  { href: "/admin/requests", label: "Material Requests", icon: ClipboardList },
  { href: "/admin/inventory", label: "Inventory Management", icon: Boxes },
  { href: "/admin/stock-history", label: "Stock History", icon: History },
];

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const router = useRouter();
  const [account, setAccount] = useState<Account | null>(null);
  const [ready, setReady] = useState(false);
  const [expanded, setExpanded] = useState(true);
  const [mobileOpen, setMobileOpen] = useState(false);
  useEffect(() => {
    if (path === "/admin/login") return;
    currentUser().then(setAccount).catch(() => router.replace("/admin/login")).finally(() => setReady(true));
  }, [path, router]);
  if (path === "/admin/login") return children;
  if (!ready) return <main className="p-8" role="status">Loading admin…</main>;
  if (account?.role !== "ADMIN") return <main className="mx-auto max-w-xl p-8"><h1 className="page-title">Access denied</h1><p>This page requires an administrator account.</p><Link href="/">Back to services</Link></main>;
  const navClass = (active: boolean) => `flex min-h-11 w-full items-center gap-3 rounded-lg px-3 text-sm font-semibold ${active ? "border-l-4 border-[#f58220] bg-white text-brand-900" : "text-white/85 hover:bg-white/10"}`;
  const onNavigate = () => setMobileOpen(false);
  return <div className="min-h-screen lg:grid lg:grid-cols-[258px_minmax(0,1fr)]">
    {mobileOpen && <button aria-label="Close navigation" onClick={() => setMobileOpen(false)} className="fixed inset-0 z-30 bg-[#012b40]/60 lg:hidden" />}
    <aside className={`fixed inset-y-0 left-0 z-40 flex w-[258px] flex-col bg-[#024a6c] p-4 text-white transition-transform lg:sticky lg:top-0 lg:h-screen lg:translate-x-0 ${mobileOpen ? "translate-x-0" : "-translate-x-full"}`}>
      <div className="flex items-center justify-between border-b border-white/15 pb-5"><div className="rounded-lg bg-white p-2"><BrandLogo linked /></div><button aria-label="Close menu" className="p-2 lg:hidden" onClick={() => setMobileOpen(false)}><X size={20} /></button></div>
      <p className="px-3 pt-5 text-xs font-bold uppercase tracking-widest text-[#75cdd1]">SoB Administration</p>
      <nav aria-label="Admin" className="mt-3 flex-1 space-y-1 overflow-y-auto">
        <Link href="/admin" onClick={onNavigate} aria-current={path === "/admin" ? "page" : undefined} className={navClass(path === "/admin")}><LayoutDashboard size={18} />Dashboard</Link>
        <button aria-expanded={expanded} aria-controls="material-navigation" onClick={() => setExpanded(!expanded)} className={navClass(childLinks.some(({ href }) => path.startsWith(href)))}><Package size={18} />Material Overview<ChevronDown size={16} className={`ml-auto transition-transform ${expanded ? "rotate-180" : ""}`} /></button>
        {expanded && <div id="material-navigation" className="ml-5 space-y-1 border-l border-white/25 pl-3">{childLinks.map(({ href, label, icon: Icon }) => <Link key={href} href={href} onClick={onNavigate} aria-current={path === href || (href === "/admin/requests" && path.startsWith("/admin/requests/")) ? "page" : undefined} className={navClass(path === href || (href === "/admin/requests" && path.startsWith("/admin/requests/")))}><Icon size={16} />{label}</Link>)}</div>}
        {[[CalendarDays, "Event Support"], [Archive, "Archived File Request"], [Copy, "Copying Request"]].map(([Icon, label]) => { const NavIcon = Icon as typeof CalendarDays; return <div key={label as string} aria-disabled="true" className="flex min-h-11 items-center gap-3 px-3 text-sm text-white/55"><NavIcon size={18} /><span>{label as string}</span><span className="ml-auto text-[10px]">Soon</span></div>; })}
      </nav>
      <button className={navClass(false)} onClick={() => signOut().then(() => router.replace("/"))}><LogOut size={18} />Logout</button>
    </aside>
    <div className="min-w-0"><header className="flex min-h-[72px] items-center justify-between gap-3 border-b border-line bg-white px-4 sm:px-7"><button className="grid size-11 place-items-center text-brand-900 lg:hidden" aria-label="Open menu" onClick={() => setMobileOpen(true)}><Menu size={22} /></button><div className="hidden text-sm font-semibold text-brand-900 lg:block">School of Business</div><div className="flex items-center gap-3"><Link href="/admin/teachers" className="inline-flex min-h-11 items-center gap-2 text-sm font-semibold text-brand-700"><Users size={17} /><span className="hidden sm:inline">Teachers</span></Link><span className="hidden h-7 w-px bg-line sm:block" /><div className="text-right"><p className="text-sm font-bold text-brand-900">{account.fullName}</p><p className="text-xs text-muted">Administrator</p></div><span aria-hidden="true" className="grid size-9 place-items-center rounded-full bg-brand-100 font-bold text-brand-900">{account.fullName.charAt(0)}</span></div></header><div className="mx-auto max-w-[1440px] p-4 sm:p-7 lg:p-9">{children}</div></div>
  </div>;
}
