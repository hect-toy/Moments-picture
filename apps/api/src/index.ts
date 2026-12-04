import pg from "pg";
import { Redis } from "ioredis";
import { buildApp } from "./app.js";
import { loadConfig } from "./config.js";
import { databaseCheck, redisCheck, storageCheck } from "./health.js";

const config = loadConfig();

const pool = config.DATABASE_URL ? new pg.Pool({ connectionString: config.DATABASE_URL }) : undefined;
const redis = config.REDIS_URL
  ? new Redis(config.REDIS_URL, { lazyConnect: true, maxRetriesPerRequest: 1 })
  : undefined;

const app = buildApp({
  logLevel: config.LOG_LEVEL,
  checks: {
    database: databaseCheck(pool),
    redis: redisCheck(redis),
    storage: storageCheck(config.PHOTOS_DIR),
  },
});

async function shutdown(signal: string) {
  app.log.info({ signal }, "Cerrando");
  await app.close();
  await pool?.end();
  redis?.disconnect();
  process.exit(0);
}
process.on("SIGINT", () => void shutdown("SIGINT"));
process.on("SIGTERM", () => void shutdown("SIGTERM"));

await app.listen({ host: config.HOST, port: config.PORT });
