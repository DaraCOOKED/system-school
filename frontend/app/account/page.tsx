"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { BrandLogo } from "@/components/common/brand-logo";
import { currentUser, signOut, type Account } from "@/features/auth/api";
import { ApiError, http } from "@/lib/http";

export default function MyAccountPage() {
  const router = useRouter();
  const [account, setAccount] = useState<Account | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  useEffect(() => {
    currentUser().then((user) => {
      if (user.role !== "TEACHER") { router.replace("/admin"); return; }
      setAccount(user);
    }).catch(() => router.replace("/login?redirect=%2Faccount")).finally(() => setLoading(false));
  }, [router]);

  async function update(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError(""); setSuccess("");
    if (newPassword !== confirmPassword) { setError("New passwords do not match."); return; }
    setBusy(true);
    try {
      await http<void>("/account/password", { method: "POST", body: JSON.stringify({ currentPassword, newPassword, confirmPassword }) });
      setCurrentPassword(""); setNewPassword(""); setConfirmPassword("");
      setAccount((current) => current ? { ...current, mustChangePassword: false } : current);
      setSuccess("Password updated. You can now use request services.");
    } catch (failure) { setError(failure instanceof ApiError ? failure.message : "Password could not be updated."); }
    finally { setBusy(false); }
  }

  if (loading || !account) return <main className="mx-auto max-w-2xl p-8" role="status">Loading account…</main>;
  return <main className="mx-auto max-w-2xl px-4 py-8 sm:px-8">
    <header className="flex items-center justify-between gap-4 border-b border-line pb-5"><BrandLogo linked /><button className="text-sm font-medium text-brand-700" onClick={() => signOut().then(() => router.replace("/"))}>Sign out</button></header>
    {!account.mustChangePassword && <Link href="/" className="mt-7 inline-block text-sm font-medium text-brand-700 hover:underline">Request services</Link>}
    <h1 className="page-title mt-7">My Account</h1>
    {account.mustChangePassword && <p role="status" className="mt-4 rounded-lg bg-brand-50 p-4 text-sm text-brand-900">Change your temporary password before using request services.</p>}
    <section className="panel panel-pad mt-6"><h2 className="text-lg font-bold text-brand-900">Account details</h2><dl className="mt-4 space-y-3"><div><dt className="text-sm text-muted">Full name</dt><dd>{account.fullName}</dd></div><div><dt className="text-sm text-muted">Email</dt><dd className="break-all">{account.email}</dd></div></dl></section>
    <form onSubmit={update} className="panel panel-pad mt-6 space-y-5"><h2 className="text-lg font-bold text-brand-900">Change Password</h2>
      <label className="block text-sm font-semibold">Current password<input type="password" autoComplete="current-password" required value={currentPassword} onChange={(event) => setCurrentPassword(event.target.value)} className="field mt-2" /></label>
      <label className="block text-sm font-semibold">New password<input type="password" autoComplete="new-password" required minLength={6} value={newPassword} onChange={(event) => setNewPassword(event.target.value)} className="field mt-2" /></label>
      <label className="block text-sm font-semibold">Confirm new password<input type="password" autoComplete="new-password" required minLength={6} value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} className="field mt-2" /></label>
      <p className="text-sm text-muted">Use at least 6 characters.</p>
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}{success && <p role="status" className="text-sm text-green-700">{success}</p>}
      <div className="flex justify-end border-t border-line pt-5"><button type="submit" disabled={busy} className="btn btn-primary w-full sm:w-auto">{busy ? "Updating…" : "Update Password"}</button></div>
    </form>
  </main>;
}
