import { describe, expect, it, vi } from "vitest";
import { ApiError } from "../api";
import { runQueue, type QueueItem } from "./uploadQueue";

const noWait = () => Promise.resolve();

describe("runQueue", () => {
  it("sube todas las fotos y respeta la concurrencia", async () => {
    let active = 0;
    let maxActive = 0;
    const upload = vi.fn(async (_f: string, onProgress: (p: number) => void) => {
      active++;
      maxActive = Math.max(maxActive, active);
      onProgress(0.5);
      await Promise.resolve();
      active--;
    });
    const result = await runQueue(["a", "b", "c", "d", "e"], upload, () => {}, { concurrency: 2, wait: noWait });
    expect(result.every((i) => i.state.kind === "done")).toBe(true);
    expect(upload).toHaveBeenCalledTimes(5);
    expect(maxActive).toBe(2);
  });

  it("reintenta cuando se corta la conexión", async () => {
    const upload = vi
      .fn()
      .mockRejectedValueOnce(new ApiError(0, "Sin conexión"))
      .mockResolvedValueOnce({});
    const [item] = await runQueue(["a"], upload, () => {}, { wait: noWait });
    expect(item!.state.kind).toBe("done");
    expect(upload).toHaveBeenCalledTimes(2);
  });

  it("no reintenta un archivo que el servidor rechaza", async () => {
    const upload = vi.fn().mockRejectedValue(new ApiError(415, "Solo se aceptan fotos"));
    const [item] = await runQueue(["a"], upload, () => {}, { wait: noWait });
    expect(item!.state).toEqual({ kind: "failed", message: "Solo se aceptan fotos", retryable: false });
    expect(upload).toHaveBeenCalledTimes(1);
  });

  it("se rinde después del máximo de intentos", async () => {
    const upload = vi.fn().mockRejectedValue(new ApiError(503, "Servidor ocupado"));
    const [item] = await runQueue(["a"], upload, () => {}, { maxAttempts: 3, wait: noWait });
    expect(item!.state).toMatchObject({ kind: "failed", retryable: true });
    expect(upload).toHaveBeenCalledTimes(3);
  });

  it("informa el progreso", async () => {
    const snapshots: QueueItem<string>[][] = [];
    await runQueue(["a"], async (_f, p) => p(0.4), (items) => snapshots.push(items), { wait: noWait });
    expect(snapshots.some((s) => s[0]!.state.kind === "uploading" && s[0]!.state.progress === 0.4)).toBe(true);
  });
});
