import { ApiError } from "../api";

export type ItemState =
  | { kind: "waiting" }
  | { kind: "uploading"; progress: number }
  | { kind: "done" }
  | { kind: "failed"; message: string; retryable: boolean };

export interface QueueItem<T> {
  id: number;
  file: T;
  state: ItemState;
}

export type Uploader<T> = (file: T, onProgress: (fraction: number) => void) => Promise<unknown>;

export interface QueueOptions {
  concurrency?: number;
  maxAttempts?: number;
  /** Espera antes de reintentar; en pruebas se reemplaza para no esperar. */
  wait?: (ms: number) => Promise<void>;
}

/** Errores que vale la pena reintentar solos: sin conexión, servidor caído o "vas muy rápido". */
export function isRetryable(err: unknown): boolean {
  if (err instanceof ApiError) return err.status === 0 || err.status === 429 || err.status >= 500;
  return true;
}

/**
 * Sube varias fotos con pocas a la vez (para no saturar el Wi-Fi del salón) y reintenta cada una
 * por separado. Avisa de cada cambio para que la pantalla muestre el progreso.
 */
export async function runQueue<T>(
  files: T[],
  upload: Uploader<T>,
  onChange: (items: QueueItem<T>[]) => void,
  { concurrency = 2, maxAttempts = 3, wait = (ms) => new Promise((r) => setTimeout(r, ms)) }: QueueOptions = {},
): Promise<QueueItem<T>[]> {
  const items: QueueItem<T>[] = files.map((file, id) => ({ id, file, state: { kind: "waiting" } }));
  const emit = () => onChange(items.map((i) => ({ ...i })));
  const set = (item: QueueItem<T>, state: ItemState) => {
    item.state = state;
    emit();
  };
  emit();

  let next = 0;
  async function worker() {
    while (next < items.length) {
      const item = items[next++]!;
      for (let attempt = 1; ; attempt++) {
        set(item, { kind: "uploading", progress: 0 });
        try {
          await upload(item.file, (p) => set(item, { kind: "uploading", progress: p }));
          set(item, { kind: "done" });
          break;
        } catch (err) {
          const retryable = isRetryable(err);
          const message = err instanceof Error ? err.message : String(err);
          if (!retryable || attempt >= maxAttempts) {
            set(item, { kind: "failed", message, retryable });
            break;
          }
          await wait(attempt * 2000);
        }
      }
    }
  }

  await Promise.all(Array.from({ length: Math.min(concurrency, items.length) }, worker));
  return items;
}
