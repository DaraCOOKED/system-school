import { http } from "@/lib/http";
export type RequestInput = { youAre: string; studentClass: string; section: string; otherRemarks: string; items: { materialId: number; quantity: number }[] };
export type CreatedRequest = { id: number; reference: string };
export function submitRequest(input: RequestInput) { return http<CreatedRequest>("/material-requests", { method: "POST", body: JSON.stringify(input) }); }
