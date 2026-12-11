"use client";

import { useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { BrandLogo } from "@/components/common/brand-logo";
import { signIn } from "@/features/auth/api";
import { ApiError } from "@/lib/http";

export function SignInShell({ admin = false }: { admin?: boolean }) {
  const router = useRouter();
  const redirect = useSearchParams().get("redirect");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError("");
    try {
      await signIn(String(form.get("email")), String(form.get("password")), admin);
      router.replace(admin ? "/admin" : redirect?.startsWith("/") && !redirect.startsWith("//") ? redirect : "/requests/material");
      router.refresh();
    } catch (failure) {
      setError(failure instanceof ApiError && failure.status === 401
        ? "Invalid credentials. Check the account email and password."
        : "Sign in is unavailable. Check that the backend and database are running.");
      setBusy(false);
    }
  }

  return <main className="flex min-h-screen items-center justify-center px-5 py-12"><div className="w-full max-w-md rounded-xl border border-line bg-white p-7 shadow-sm sm:p-9"><BrandLogo linked /><h1 className="mt-10 text-2xl font-semibold text-brand-900">{admin ? "Admin sign in" : "Teacher sign in"}</h1><p className="mt-2 text-sm text-muted">Use your School of Business account to continue.</p><form onSubmit={submit} className="mt-8 space-y-5"><div><label className="block text-sm font-medium" htmlFor="email">Email address</label><input id="email" type="text" name="email" autoComplete="username" required className="mt-1 block min-h-11 w-full rounded-lg border border-line px-3 focus:border-brand-600" /></div><div><label className="block text-sm font-medium" htmlFor="password">Password</label><input id="password" type="password" name="password" autoComplete="current-password" required className="mt-1 block min-h-11 w-full rounded-lg border border-line px-3 focus:border-brand-600" /></div>{error && <p role="alert" className="text-sm text-red-700">{error}</p>}<button type="submit" disabled={busy} className="min-h-11 w-full rounded-lg bg-brand-600 px-4 font-semibold text-white hover:bg-brand-700 disabled:opacity-55">{busy ? "Signing in…" : "Sign in"}</button></form><Link href="/" className="mt-7 inline-flex items-center gap-2 text-sm font-medium text-brand-700 hover:underline"><ArrowLeft size={16} aria-hidden="true" />Back to services</Link></div></main>;
}
