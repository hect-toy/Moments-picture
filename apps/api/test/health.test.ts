import { mkdtemp, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { afterAll, beforeAll, describe, expect, it } from "vitest";
import { buildApp } from "../src/app.js";
import { storageCheck, type HealthChecks } from "../src/health.js";
import { loadConfig } from "../src/config.js";

const ok = async () => "ok" as const;
const fail = async () => "error" as const;
const skip = async () => "skipped" as const;

function checks(overrides: Partial<HealthChecks> = {}): HealthChecks {
  return { database: ok, redis: ok, storage: ok, ...overrides };
}

describe("GET /api/health", () => {
  it("responde 200 cuando todo está bien", async () => {
    const app = buildApp({ checks: checks(), logLevel: "silent" });
    const res = await app.inject({ method: "GET", url: "/api/health" });
    expect(res.statusCode).toBe(200);
    expect(res.json()).toEqual({
      status: "ok",
      checks: { database: "ok", redis: "ok", storage: "ok" },
    });
  });

  it("responde 503 si falla una dependencia", async () => {
    const app = buildApp({ checks: checks({ storage: fail }), logLevel: "silent" });
    const res = await app.inject({ method: "GET", url: "/api/health" });
    expect(res.statusCode).toBe(503);
    expect(res.json().status).toBe("degraded");
  });

  it("no falla por dependencias no configuradas", async () => {
    const app = buildApp({ checks: checks({ database: skip, redis: skip }), logLevel: "silent" });
    const res = await app.inject({ method: "GET", url: "/api/health" });
    expect(res.statusCode).toBe(200);
  });
});

describe("storageCheck", () => {
  let dir: string;
  beforeAll(async () => {
    dir = await mkdtemp(join(tmpdir(), "moments-"));
  });
  afterAll(async () => {
    await rm(dir, { recursive: true, force: true });
  });

  it("acepta una carpeta con permiso de escritura", async () => {
    expect(await storageCheck(dir)()).toBe("ok");
  });

  it("detecta una carpeta que no existe", async () => {
    expect(await storageCheck(join(dir, "no-existe"))()).toBe("error");
  });
});

describe("loadConfig", () => {
  it("usa valores por defecto", () => {
    const config = loadConfig({});
    expect(config.PORT).toBe(3000);
    expect(config.PHOTOS_DIR).toBe("/data/photos");
  });

  it("rechaza una URL de base de datos inválida", () => {
    expect(() => loadConfig({ DATABASE_URL: "no-es-url" })).toThrow(/Configuración inválida/);
  });
});
