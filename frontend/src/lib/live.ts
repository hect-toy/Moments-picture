import { useEffect, useRef } from "react";
import type { GalleryPhoto } from "../api";

export type LiveEvent =
  | { type: "photo.approved"; photo: GalleryPhoto }
  | { type: "photo.pending"; photo: GalleryPhoto }
  | { type: "photo.hidden"; id: string };

/**
 * Escucha los avisos en vivo del servidor (Server-Sent Events). EventSource se reconecta solo si se cae
 * la red; al reconectar se llama a onReconnect para pedir lo que se haya perdido mientras tanto.
 */
export function useLiveEvents(url: string | null, onEvent: (e: LiveEvent) => void, onReconnect?: () => void) {
  const handlers = useRef({ onEvent, onReconnect });
  handlers.current = { onEvent, onReconnect };

  useEffect(() => {
    if (!url || typeof EventSource === "undefined") return;
    const source = new EventSource(url, { withCredentials: true });
    let opened = false;
    source.addEventListener("ready", () => {
      if (opened) handlers.current.onReconnect?.();
      opened = true;
    });
    const photo = (type: "photo.approved" | "photo.pending") => (m: MessageEvent<string>) =>
      handlers.current.onEvent({ type, photo: JSON.parse(m.data) as GalleryPhoto });
    source.addEventListener("photo.approved", photo("photo.approved"));
    source.addEventListener("photo.pending", photo("photo.pending"));
    source.addEventListener("photo.hidden", (m: MessageEvent<string>) =>
      handlers.current.onEvent({ type: "photo.hidden", id: (JSON.parse(m.data) as { id: string }).id }),
    );
    return () => source.close();
  }, [url]);
}

/** Pone arriba las fotos nuevas sin duplicar (un aviso puede llegar dos veces al reconectar). */
export function prependPhotos(current: GalleryPhoto[], incoming: GalleryPhoto[]): GalleryPhoto[] {
  const known = new Set(current.map((p) => p.id));
  const fresh = incoming.filter((p) => !known.has(p.id));
  return fresh.length ? [...fresh, ...current] : current;
}

export function removePhoto(current: GalleryPhoto[], id: string): GalleryPhoto[] {
  return current.some((p) => p.id === id) ? current.filter((p) => p.id !== id) : current;
}
