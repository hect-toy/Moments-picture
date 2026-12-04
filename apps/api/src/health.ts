import { access, constants } from "node:fs/promises";
import type { Pool } from "pg";
import type { Redis } from "ioredis";

export type CheckResult = "ok" | "error" | "skipped";
export type HealthCheck = () => Promise<CheckResult>;

export interface HealthChecks {
  database: HealthCheck;
  redis: HealthCheck;
  storage: HealthCheck;
}

const skipped: HealthCheck = async () => "skipped";

async function safely(fn: () => Promise<unknown>): Promise<CheckResult> {
  try {
    await fn();
    return "ok";
  } catch {
    return "error";
  }
}

export function databaseCheck(pool: Pool | undefined): HealthCheck {
  if (!pool) return skipped;
  return () => safely(() => pool.query("select 1"));
}

export function redisCheck(redis: Redis | undefined): HealthCheck {
  if (!redis) return skipped;
  return () => safely(() => redis.ping());
}

/** La carpeta de fotos (en el NAS) debe existir y permitir escritura. */
export function storageCheck(dir: string): HealthCheck {
  return () => safely(() => access(dir, constants.W_OK));
}
