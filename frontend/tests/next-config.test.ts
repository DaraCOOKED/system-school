import { afterEach, describe, expect, it, vi } from "vitest";

afterEach(() => {
  vi.unstubAllEnvs();
  vi.resetModules();
});

describe("the backend rewrite", () => {
  it("uses the configured backend origin and preserves the API prefix", async () => {
    vi.stubEnv("BACKEND_URL", "https://backend.example.test/");
    const { default: config } = await import("../next.config");

    await expect(config.rewrites?.()).resolves.toEqual([
      {
        source: "/api/:path*",
        destination: "https://backend.example.test/api/:path*",
      },
    ]);
  });

  it("defaults to the local backend on port 8080", async () => {
    vi.stubEnv("BACKEND_URL", undefined);
    const { default: config } = await import("../next.config");

    await expect(config.rewrites?.()).resolves.toEqual([
      {
        source: "/api/:path*",
        destination: "http://localhost:8080/api/:path*",
      },
    ]);
  });
});
