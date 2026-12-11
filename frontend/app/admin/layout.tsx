"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { LayoutDashboard, ClipboardList, Boxes, Users, LogOut } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";

const links = [
  { href: "/admin", label: "Dashboard", icon: LayoutDashboard },
  { href: "/admin/requests", label: "Requests", icon: ClipboardList },
  { href: "/admin/inventory", label: "Inventory", icon: Boxes },
  { href: "/admin/teachers", label: "Teachers", icon: Users },
];

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const router = useRouter();
  const [account, setAccount] = useState<Account | null>(null);
  const [ready, setReady] = useState(false);
  useEffect(() => {
    if (path === "/admin/login") return;
    currentUser().then(setAccount).catch(() => router.replace("/admin/login"))
      .finally(() => setReady(true));
  }, [path, router]);

  if (path === "/admin/login") return children;
  if (!ready) return <main className="p-8" role="status">Loading admin…</main>;
  if (account?.role !== "ADMIN") return <main className="mx-auto max-w-xl p-8"><h1 className="text-2xl font-semibold">Access denied</h1><p>This page requires an administrator account.</p><Link href="/">Back to services</Link></main>;
  return <div className="min-h-screen lg:grid lg:grid-cols-[240px_1fr]"><aside className="border-b border-line bg-white p-5 lg:min-h-screen lg:border-b-0 lg:border-r"><BrandLogo linked /><nav aria-label="Admin" className="mt-6 flex gap-2 overflow-x-auto lg:flex-col">{links.map(({ href, label, icon: Icon }) => <Link key={href} href={href} aria-current={path === href ? "page" : undefined} className={`inline-flex min-h-11 shrink-0 items-center gap-3 rounded-lg px-3 text-sm font-medium ${path === href ? "bg-brand-50 text-brand-900" : "text-muted hover:bg-slate-50"}`}><Icon size={18} />{label}</Link>)}</nav></aside><div><header className="flex min-h-16 items-center justify-between gap-4 border-b border-line bg-white px-5 lg:px-8"><span className="font-medium">{account.fullName}</span><button onClick={() => signOut().then(() => router.replace("/"))} className="inline-flex items-center gap-2 text-sm text-brand-700"><LogOut size={17} />Sign out</button></header><div className="mx-auto max-w-6xl p-5 lg:p-8">{children}</div></div></div>;
}
