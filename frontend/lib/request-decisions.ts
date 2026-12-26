export type MaterialDecision = "approve" | "delay" | "reject";

export function allowedMaterialActions(status: string): MaterialDecision[] {
  if (status === "PENDING") return ["approve", "delay", "reject"];
  if (status === "DELAYED") return ["approve", "reject"];
  return [];
}
