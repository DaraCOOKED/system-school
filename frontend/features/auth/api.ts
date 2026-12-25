import { http } from "@/lib/http";

export type Account = { id: number; fullName: string; email: string; role: "TEACHER" | "ADMIN"; mustChangePassword: boolean };

export async function signIn(email: string, password: string, admin: boolean) {
  await http<{ token: string }>("/auth/csrf");
  return http<Account>(admin ? "/admin/auth/login" : "/auth/login", {
    method: "POST", body: JSON.stringify({ email, password }),
  });
}

export function currentUser() { return http<Account>("/auth/me"); }
export function signOut() { return http<void>("/auth/logout", { method: "POST" }); }
