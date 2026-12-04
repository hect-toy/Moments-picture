export type Check = "ok" | "error";

export interface Health {
  status: "ok" | "degraded";
  checks: Record<string, Check>;
}

export async function fetchHealth(signal?: AbortSignal): Promise<Health> {
  const res = await fetch("/api/health", { signal });
  // 503 también trae el detalle de qué falla.
  if (res.status !== 200 && res.status !== 503) {
    throw new Error(`El servidor respondió ${res.status}`);
  }
  return (await res.json()) as Health;
}
