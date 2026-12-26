import { describe, expect, it } from "vitest";
import { allowedMaterialActions } from "../lib/request-decisions";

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
