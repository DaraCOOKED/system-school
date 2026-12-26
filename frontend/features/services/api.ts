import { http } from "@/lib/http";

export const serviceCodes = ["event-support", "archived-files", "copying"] as const;
export type ServiceCode = (typeof serviceCodes)[number];
export function isServiceCode(value: string): value is ServiceCode {
  return serviceCodes.some((code) => code === value);
}

export type FormField = {
  key: string; label: string; type: "identity" | "emailIdentity" | "text" | "textarea" | "select" | "radio" | "checkboxes" | "number" | "date" | "time" | "datetime-local";
  required: boolean; options: string[] | null; visibleWhenKey: string | null; visibleWhenValue: string | null;
};
export type FormSection = { title: string; description: string | null; optional: boolean | null; showFor: string[] | null; fields: FormField[] };
export type ServiceForm = { code: ServiceCode; title: string; description: string | null; sections: FormSection[] };
export type Answer = string | string[];
export type ServiceRequestRow = { id: number; service_code: ServiceCode; requester_name: string; summary: string; status: string; created_at: string; decided_at: string | null; answers?: string };
export type ServiceRequestDetail = ServiceRequestRow & { requester_email: string; answers: Record<string, Answer>; decision_reason: string | null; decided_by_name: string | null; history: { id: number; status: string; reason: string | null; actor_name: string; created_at: string }[]; notifications: { id: number; status: string; attempt_count: number; provider_message_id: string | null; last_error: string | null; sent_at: string | null }[] };
export type ServiceSummary = { total: number; pending: number; approved: number; rejected: number };

export const getForm = (code: ServiceCode) => http<ServiceForm>(`/service-requests/${code}/form`);
export const submitServiceRequest = (code: ServiceCode, answers: Record<string, Answer>) =>
  http<{ id: number; reference: string }>(`/service-requests/${code}`, { method: "POST", body: JSON.stringify({ answers }) });
