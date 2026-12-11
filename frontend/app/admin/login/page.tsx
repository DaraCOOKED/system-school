import { Suspense } from "react";
import { SignInShell } from "@/components/common/sign-in-shell";
export default function AdminLoginPage() {
  return <Suspense fallback={<main className="p-8">Loading sign in…</main>}><SignInShell admin /></Suspense>;
}
