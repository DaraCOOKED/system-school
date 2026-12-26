import { describe, expect, it } from "vitest";
import { allowedMaterialActions, allowedPreviewActions, type PreviewKind } from "../lib/request-decisions";

describe("material request hover actions", () => {
  it("allows all three decisions only while pending", () => {
    expect(allowedMaterialActions("PENDING")).toEqual(["approve", "delay", "reject"]);
  });

  it("keeps only remaining actions for delayed requests", () => {
    expect(allowedMaterialActions("DELAYED")).toEqual(["approve", "reject"]);
  });

  it("offers no actions after a final decision", () => {
    expect(allowedMaterialActions("APPROVED")).toEqual([]);
    expect(allowedMaterialActions("REJECTED")).toEqual([]);
  });
});

describe("quick preview decisions across request modules", () => {
  const kinds: PreviewKind[] = ["material", "event-support", "archived-files", "copying"];
  for (const kind of kinds) {
    it(`${kind} exposes only supported pending and delayed actions`, () => {
      expect(allowedPreviewActions(kind, "PENDING")).toEqual(kind === "material"
        ? ["approve", "delay", "reject"] : ["service-approve", "service-reject"]);
      expect(allowedPreviewActions(kind, "DELAYED")).toEqual(kind === "material" ? ["approve", "reject"] : []);
    });
    it(`${kind} is read-only after a final decision or in history`, () => {
      expect(allowedPreviewActions(kind, "APPROVED")).toEqual([]);
      expect(allowedPreviewActions(kind, "REJECTED")).toEqual([]);
      expect(allowedPreviewActions(kind, "PENDING", true)).toEqual([]);
    });
  }
});
