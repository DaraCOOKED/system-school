"use client";

import { useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, Eye, EyeOff, LockKeyhole, Mail } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { signIn } from "@/features/auth/api";
import { ApiError } from "@/lib/http";

export function SignInShell({ admin = false }: { admin?: boolean }) {
  const router = useRouter();
  const redirect = useSearchParams().get("redirect");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true); setError("");
    try {
      const account = await signIn(String(form.get("email")), String(form.get("password")), admin);
      router.replace(account.mustChangePassword ? "/account" : admin ? "/admin" : redirect?.startsWith("/") && !redirect.startsWith("//") ? redirect : "/requests/material");
      router.refresh();
    } catch (failure) {
      setError(failure instanceof ApiError && failure.status === 401 ? "Invalid credentials. Check the account email and password." : "Sign in is unavailable. Check that the backend and database are running.");
      setBusy(false);
    }
  }
  return <main className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top,#e5f5f8,transparent_52%)] px-4 py-10"><div className="panel w-full max-w-md border-brand-100 p-7 shadow-xl shadow-brand-900/10 sm:p-10"><div className="flex justify-center"><BrandLogo linked /></div><div className="mt-5 text-center"><h1 className="page-title">{admin ? "Admin Login" : "Teacher Login"}</h1><p className="page-subtitle">{admin ? "Sign in to manage material requests." : "Sign in to request materials."}</p></div><form onSubmit={submit} className="mt-8 space-y-5"><div><label className="block text-sm font-bold text-brand-900" htmlFor="email">Email address</label><div className="relative mt-2"><Mail size={18} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted" /><input id="email" type="email" name="email" autoComplete="username" placeholder="Enter your email address" required className="field field-icon-left" /></div></div><div><label className="block text-sm font-bold text-brand-900" htmlFor="password">Password</label><div className="relative mt-2"><LockKeyhole size={18} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted" /><input id="password" type={showPassword ? "text" : "password"} name="password" autoComplete="current-password" placeholder="Enter your password" required className="field field-icon-left field-icon-right" /><button type="button" onClick={() => setShowPassword(!showPassword)} aria-label={showPassword ? "Hide password" : "Show password"} aria-pressed={showPassword} className="absolute right-3 top-1/2 -translate-y-1/2 text-brand-700">{showPassword ? <EyeOff size={19} /> : <Eye size={19} />}</button></div></div>{error && <p role="alert" className="text-sm text-red-700">{error}</p>}<button type="submit" disabled={busy} className="btn btn-primary w-full">{busy ? "Signing in…" : "Sign in"}</button></form><Link href="/" className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-brand-700"><ArrowLeft size={16} />Back to homepage</Link></div></main>;
}
