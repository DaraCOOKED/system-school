import { describe, expect, it } from "vitest";
import { pickupInstant, pickupValidationMessage } from "../lib/pickup-time";

describe("approval pickup time", () => {
  const now = Date.parse("2026-12-11T08:00:00Z");

  it("interprets the entered time in Phnom Penh regardless of browser timezone", () => {
    expect(pickupInstant("2026-12-11T16:00")).toBe(Date.parse("2026-12-11T09:00:00Z"));
    expect(pickupValidationMessage("2026-12-11T16:00", now)).toBeNull();
  });

  it("explains missing, invalid, and past times", () => {
    expect(pickupValidationMessage("", now)).toContain("Choose a pickup");
    expect(pickupValidationMessage("2026-02-30T16:00", now)).toContain("valid");
    expect(pickupValidationMessage("2026-12-11T14:00", now)).toContain("future");
  });
});
