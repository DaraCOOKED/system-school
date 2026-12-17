"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Archive, Boxes, CalendarDays, ChartColumn, ChevronDown, ChevronLeft, ChevronRight, ClipboardList, Copy, History, LayoutDashboard, LogOut, Menu, Package, Users, X } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";

const childLinks = [
  { href: "/admin/material-overview", label: "Overview", icon: LayoutDashboard },
  { href: "/admin/requests", label: "Material Requests", icon: ClipboardList },
  { href: "/admin/inventory", label: "Inventory Management", icon: Boxes },
  { href: "/admin/stock-history", label: "Stock History", icon: History },
  { href: "/admin/reports", label: "Reports & Analytics", icon: ChartColumn },
];
const preferencesKey = "sob-admin-sidebar";

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const router = useRouter();
  const [account, setAccount] = useState<Account | null>(null);
  const [ready, setReady] = useState(false);
  const [expanded, setExpanded] = useState(true);
  const [width, setWidth] = useState(280);
  const [preferencesReady, setPreferencesReady] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [floatingMenu, setFloatingMenu] = useState(false);
  const resizing = useRef(false);
  useEffect(() => { if (path === "/admin/login") return; currentUser().then(setAccount).catch(() => router.replace("/admin/login")).finally(() => setReady(true)); }, [path, router]);
  useEffect(() => {
    try { const saved = localStorage.getItem(preferencesKey); if (saved) { const parsed = JSON.parse(saved) as { expanded?: boolean; width?: number }; if (typeof parsed.expanded === "boolean") setExpanded(parsed.expanded); if (typeof parsed.width === "number") setWidth(Math.min(340, Math.max(200, parsed.width))); } } catch { /* Use defaults if browser storage is unavailable. */ }
    setPreferencesReady(true);
  }, []);
  useEffect(() => { if (preferencesReady) localStorage.setItem(preferencesKey, JSON.stringify({ expanded, width })); }, [expanded, width, preferencesReady]);
  useEffect(() => {
    function move(event: PointerEvent) { if (resizing.current) setWidth(Math.min(340, Math.max(200, event.clientX))); }
    function stop() { resizing.current = false; }
    window.addEventListener("pointermove", move); window.addEventListener("pointerup", stop);
    return () => { window.removeEventListener("pointermove", move); window.removeEventListener("pointerup", stop); };
  }, []);
  if (path === "/admin/login") return children;
  if (!ready) return <main className="p-8" role="status">Loading admin…</main>;
  if (account?.role !== "ADMIN") return <main className="mx-auto max-w-xl p-8"><h1 className="page-title">Access denied</h1><p>This page requires an administrator account.</p><Link href="/">Back to services</Link></main>;

  const activeMaterialPage = childLinks.some(({ href }) => path.startsWith(href));
  const compact = expanded && width <= 220;
  const navClass = (active: boolean, iconOnly: boolean) => `flex ${compact ? "min-h-9 gap-2 px-2 text-[13px]" : "min-h-11 gap-3 px-3 text-sm"} w-full items-center rounded-lg font-semibold transition-colors ${iconOnly ? "justify-center px-2" : ""} ${active ? "border-l-4 border-[#f58220] bg-white text-brand-900" : "text-white/85 hover:bg-white/10"}`;
  const onNavigate = () => { setMobileOpen(false); setFloatingMenu(false); };
  function navigation(iconOnly: boolean) {
    return <>
      <Link href="/admin" onClick={onNavigate} title={compact || iconOnly ? "Dashboard" : undefined} aria-label={iconOnly ? "Dashboard" : undefined} aria-current={path === "/admin" ? "page" : undefined} className={navClass(path === "/admin", iconOnly)}><LayoutDashboard size={compact ? 16 : 18} />{!iconOnly && "Dashboard"}</Link>
      <button aria-expanded={compact || iconOnly ? floatingMenu : expanded} onClick={() => compact || iconOnly ? setFloatingMenu(!floatingMenu) : setExpanded(!expanded)} title={compact || iconOnly ? "Material Overview" : undefined} aria-label={iconOnly ? "Material Overview" : undefined} className={navClass(activeMaterialPage, iconOnly)}><Package size={compact ? 16 : 18} />{!iconOnly && <><span className="truncate whitespace-nowrap">{compact ? "Materials" : "Material Overview"}</span><ChevronDown size={16} className={`ml-auto transition-transform ${expanded ? "rotate-180" : ""}`} /></>}</button>
      {!iconOnly && expanded && <div className="ml-5 space-y-1 border-l border-white/25 pl-3">{childLinks.map(({ href, label, icon: Icon }) => { const active = path === href || (href === "/admin/requests" && path.startsWith("/admin/requests/")); return <Link key={href} href={href} onClick={onNavigate} aria-current={active ? "page" : undefined} title={compact ? label : undefined} className={navClass(active, false)}><Icon size={compact ? 15 : 16} /><span className="min-w-0 whitespace-normal leading-tight">{compact ? ({ "Material Requests": "Requests", "Inventory Management": "Inventory" }[label] ?? label) : label}</span></Link>; })}</div>}
      {[[CalendarDays, "Event Support", "/admin/services/event-support"], [Archive, "Archived File Request", "/admin/services/archived-files"], [Copy, "Copying Request", "/admin/services/copying"]].map(([Icon, label, href]) => { const NavIcon = Icon as typeof CalendarDays; const active = path.startsWith(href as string); return <Link key={href as string} href={href as string} onClick={onNavigate} aria-current={active ? "page" : undefined} title={compact || iconOnly ? label as string : undefined} aria-label={iconOnly ? label as string : undefined} className={navClass(active, iconOnly)}><NavIcon size={18} />{!iconOnly && <span className="truncate whitespace-nowrap">{label as string}</span>}</Link>; })}
    </>;
  }
  function sidebar(mobile = false) {
    const iconOnly = !expanded && !mobile;
    return <aside style={mobile ? undefined : { width: iconOnly ? 60 : width }} className={`relative flex shrink-0 flex-col bg-[#024a6c] p-3 text-white ${mobile ? "h-full w-[min(300px,85vw)]" : "hidden h-screen transition-[width] duration-200 ease-in-out lg:sticky lg:top-0 lg:flex"}`}>
      <div className={`relative flex shrink-0 items-center justify-center border-b border-white/15 py-2 ${iconOnly ? "min-h-[48px]" : "min-h-[56px]"}`}><BrandLogo linked light size={iconOnly ? "mini" : compact ? "compact" : "normal"} />{mobile && <button aria-label="Close menu" className="absolute right-0 top-1/2 -translate-y-1/2 p-2" onClick={() => setMobileOpen(false)}><X size={20} /></button>}</div>
      {!iconOnly && <p className="px-3 pt-5 text-xs font-bold uppercase tracking-widest text-[#75cdd1]">SoB Administration</p>}
      <nav aria-label="Admin" className="relative mt-3 flex-1 space-y-1 overflow-y-auto">{navigation(iconOnly)}{(compact || iconOnly) && floatingMenu && <div className="absolute left-[calc(100%+12px)] top-11 z-50 w-64 rounded-xl border border-white/15 bg-[#024a6c] p-2 shadow-xl">{childLinks.map(({ href, label, icon: Icon }) => { const active = path === href || (href === "/admin/requests" && path.startsWith("/admin/requests/")); return <Link key={href} href={href} onClick={onNavigate} aria-current={active ? "page" : undefined} title={compact ? label : undefined} className={`flex ${compact ? "min-h-9 gap-2 px-2 text-[13px]" : "min-h-11 gap-3 px-3 text-sm"} items-center rounded-lg font-semibold ${active ? "bg-white text-brand-900" : "text-white/85 hover:bg-white/10"}`}><Icon size={compact ? 15 : 17} /><span className="whitespace-normal leading-tight">{compact ? ({ "Material Requests": "Requests", "Inventory Management": "Inventory" }[label] ?? label) : label}</span></Link>; })}</div>}</nav>
      <button title={compact || iconOnly ? "Logout" : undefined} aria-label={iconOnly ? "Logout" : undefined} className={navClass(false, iconOnly)} onClick={() => signOut().then(() => router.replace("/"))}><LogOut size={18} />{!iconOnly && "Logout"}</button>
      {!mobile && <div role="separator" aria-orientation="vertical" aria-label="Resize sidebar" onPointerDown={(event) => { event.preventDefault(); resizing.current = true; }} className="absolute -right-1 top-0 z-20 hidden h-full w-2 cursor-col-resize lg:block hover:bg-[#75cdd1]/40" />}
    </aside>;
  }
  return <div className="min-h-screen lg:flex">
    {mobileOpen && <div className="fixed inset-0 z-50 lg:hidden"><button aria-label="Close navigation" onClick={() => setMobileOpen(false)} className="absolute inset-0 bg-[#012b40]/60" />{sidebar(true)}</div>}
    {sidebar()}
    <div className="min-w-0 flex-1"><header className="flex min-h-[72px] items-center justify-between gap-3 border-b border-line bg-white px-4 sm:px-7"><button className="grid size-11 place-items-center text-brand-900 lg:hidden" aria-label="Open menu" onClick={() => setMobileOpen(true)}><Menu size={22} /></button><button className="hidden size-10 place-items-center rounded-lg text-brand-900 hover:bg-brand-50 lg:grid" aria-label={expanded ? "Collapse sidebar" : "Expand sidebar"} title={expanded ? "Collapse sidebar" : "Expand sidebar"} onClick={() => { setFloatingMenu(false); setExpanded(!expanded); }}>{expanded ? <ChevronLeft size={20} /> : <ChevronRight size={20} />}</button><div className="hidden text-sm font-semibold text-brand-900 lg:block">School of Business</div><div className="flex items-center gap-3"><Link href="/admin/teachers" className="inline-flex min-h-11 items-center gap-2 text-sm font-semibold text-brand-700"><Users size={17} /><span className="hidden sm:inline">Teachers</span></Link><span className="hidden h-7 w-px bg-line sm:block" /><div className="text-right"><p className="text-sm font-bold text-brand-900">{account.fullName}</p><p className="text-xs text-muted">Administrator</p></div><span aria-hidden="true" className="grid size-9 place-items-center rounded-full bg-brand-100 font-bold text-brand-900">{account.fullName.charAt(0)}</span></div></header><div className="mx-auto max-w-[1440px] p-4 sm:p-7 lg:p-9">{children}</div></div>
  </div>;
}
