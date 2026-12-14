import { http } from "@/lib/http";
export type Material = { id: number; name: string; unit: string; category: string | null; description: string | null; imageUrl: string | null };
export function listMaterials() { return http<Material[]>("/materials"); }
