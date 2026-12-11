import { http } from "@/lib/http";
export type Material = { id: number; name: string; unit: string; stockQuantity: number; lowStockThreshold: number };
export function listMaterials() { return http<Material[]>("/materials"); }
