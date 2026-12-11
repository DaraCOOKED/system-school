import { http } from "@/lib/http";
export type RequestInput = { position: string; department: string; otherDepartment: string; otherRemarks: string; items: { materialId: number; quantity: number }[] };
export type CreatedRequest = { id: number; reference: string };
export function submitRequest(input: RequestInput) { return http<CreatedRequest>("/material-requests", { method: "POST", body: JSON.stringify(input) }); }
