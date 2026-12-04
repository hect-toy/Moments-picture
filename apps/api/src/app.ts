import Fastify, { type FastifyInstance } from "fastify";
import type { HealthChecks } from "./health.js";

export interface AppOptions {
  checks: HealthChecks;
  logLevel?: string;
}

export function buildApp({ checks, logLevel = "info" }: AppOptions): FastifyInstance {
  const app = Fastify({ logger: { level: logLevel } });

  app.get("/api/health", async (_req, reply) => {
    const [database, redis, storage] = await Promise.all([
      checks.database(),
      checks.redis(),
      checks.storage(),
    ]);
    const results = { database, redis, storage };
    const healthy = Object.values(results).every((r) => r !== "error");
    return reply.code(healthy ? 200 : 503).send({
      status: healthy ? "ok" : "degraded",
      checks: results,
    });
  });

  app.get("/", async () => ({ name: "Moments", message: "Hola desde Moments" }));

  return app;
}
