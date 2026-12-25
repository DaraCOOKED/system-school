"use client";

import { useEffect, useState } from "react";
import { ApiError, http } from "@/lib/http";
import { EmptyState, PageHeading, StatusBadge } from "@/components/common/ui";

type Teacher = {
  id: number;
  full_name: string;
  email: string;
  active: boolean;
};

export default function TeachersPage() {
  const [teachers, setTeachers] = useState<Teacher[]>([]);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try {
      setTeachers(await http<Teacher[]>("/admin/teachers"));
      setError("");
    } catch {
      setError("Teacher accounts could not be loaded.");
    }
  }
  useEffect(() => {
    void refresh();
  }, []);

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setFieldErrors({});
    setSuccess("");
    try {
      await http("/admin/teachers", {
        method: "POST",
        body: JSON.stringify({ fullName: name.trim(), email: email.trim() }),
      });
      setName("");
      setEmail("");
      await refresh();
      setSuccess(
        "Teacher created. The email provider accepted the temporary credentials for delivery.",
      );
    } catch (failure) {
      if (failure instanceof ApiError && failure.fields) {
        setFieldErrors(failure.fields);
        const details = Object.entries(failure.fields)
          .map(([field, message]) => `${field}: ${message}`)
          .join(" ");
        setError(`${failure.message} ${details}`);
      } else
        setError(
          failure instanceof Error
            ? failure.message
            : "Could not create teacher.",
        );
    } finally {
      setBusy(false);
    }
  }

  async function changeActive(teacher: Teacher) {
    setBusy(true);
    setError("");
    try {
      await http(`/admin/teachers/${teacher.id}`, {
        method: "PATCH",
        body: JSON.stringify({ active: !teacher.active }),
      });
      await refresh();
    } catch (failure) {
      setError(
        failure instanceof Error
          ? failure.message
          : "Could not update teacher.",
      );
    } finally {
      setBusy(false);
    }
  }

  async function deleteTeacher(teacher: Teacher) {
    if (!window.confirm(`Remove ${teacher.full_name}'s access and hide this teacher from the list? Request history will be kept.`)) return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await http(`/admin/teachers/${teacher.id}`, { method: "DELETE" });
      setTeachers((current) => current.filter((row) => row.id !== teacher.id));
      setSuccess(`${teacher.full_name} was removed. Request history was retained.`);
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Could not remove teacher.");
    } finally {
      setBusy(false);
    }
  }

  async function resetPassword(teacher: Teacher) {
    if (
      !window.confirm(
        `Reset the password for ${teacher.email} and email new temporary credentials? The previous password will stop working.`,
      )
    )
      return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await http(`/admin/teachers/${teacher.id}/resend-credentials`, {
        method: "POST",
      });
      setSuccess(
        `New credentials for ${teacher.email} were accepted by the email provider. The previous password is invalid.`,
      );
    } catch (failure) {
      setError(
        failure instanceof Error
          ? failure.message
          : "Could not resend credentials.",
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <main>
      <PageHeading
        title="Teachers"
        description="Create accounts for authorized requesters and manage their access."
      />
      <form
        onSubmit={create}
        className="panel panel-pad mt-7 grid gap-3 md:grid-cols-3"
      >
        <label className="text-sm font-medium">
          Full name
          <input
            required
            maxLength={255}
            value={name}
            onChange={(event) => setName(event.target.value)}
            className="field mt-1"
          />
        </label>
        <label className="text-sm font-medium">
          Email
          <input
            required
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="field mt-1"
          />
        </label>
        <button disabled={busy} className="btn btn-primary self-end">
          {busy ? "Sending account email…" : "Generate Password & Add Teacher"}
        </button>
      </form>
      {success && (
        <p role="status" className="mt-4 text-green-700">
          {success}
        </p>
      )}
      {error && (
        <p role="alert" className="mt-4 text-red-700">
          {error}
        </p>
      )}
      <section className="panel mt-7 overflow-x-auto">
        <table className="data-table min-w-[580px]">
          <thead>
            <tr>
              <th className="p-4">Name</th>
              <th className="p-4">Email</th>
              <th className="p-4">Status</th>
              <th className="p-4">Actions</th>
            </tr>
          </thead>
          <tbody>
            {teachers.map((teacher) => (
              <tr key={teacher.id} className="border-t border-line">
                <td className="p-4">{teacher.full_name}</td>
                <td className="p-4">{teacher.email}</td>
                <td className="p-4">
                  <StatusBadge
                    status={teacher.active ? "Active" : "Inactive"}
                  />
                </td>
                <td className="flex gap-3 p-4">
                  <button
                    disabled={busy}
                    onClick={() => changeActive(teacher)}
                    className="text-brand-700 underline disabled:opacity-50"
                  >
                    {teacher.active ? "Deactivate" : "Activate"}
                  </button>
                  <button
                    disabled={busy}
                    onClick={() => deleteTeacher(teacher)}
                    className="text-red-700 underline disabled:opacity-50"
                  >
                    Delete
                  </button>
                  <button
                    disabled={busy || !teacher.active}
                    onClick={() => resetPassword(teacher)}
                    className="text-brand-700 underline disabled:opacity-50"
                  >
                    Reset password
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {teachers.length === 0 && !error && (
          <EmptyState>No teachers yet.</EmptyState>
        )}
      </section>
    </main>
  );
}
