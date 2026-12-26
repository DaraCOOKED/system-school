export type MaterialDecision = "approve" | "delay" | "reject";

export function allowedMaterialActions(status: string): MaterialDecision[] {
  if (status === "PENDING") return ["approve", "delay", "reject"];
  if (status === "DELAYED") return ["approve", "reject"];
  return [];
}

export type PreviewKind = "material" | "event-support" | "archived-files" | "copying";
export type PreviewAction = MaterialDecision | "service-approve" | "service-reject";

export function allowedPreviewActions(kind: PreviewKind, status: string, readOnly = false): PreviewAction[] {
  if (readOnly) return [];
  if (kind === "material") return allowedMaterialActions(status);
  return status === "PENDING" ? ["service-approve", "service-reject"] : [];
}
