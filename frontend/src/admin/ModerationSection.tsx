import { useCallback, useEffect, useState } from "react";
import { admin, type GalleryPhoto, type PhotoStatus } from "../api";
import { prependPhotos, removePhoto, useLiveEvents } from "../lib/live";

type Tab = Extract<PhotoStatus, "pending" | "approved" | "hidden">;
const TABS: { id: Tab; label: string }[] = [
  { id: "pending", label: "Por aprobar" },
  { id: "approved", label: "Publicadas" },
  { id: "hidden", label: "Ocultas" },
];

/** Moderación: aprobar u ocultar fotos. Ocultar las quita de la galería y de las pantallas al momento. */
export function ModerationSection({ eventId, preModeration }: { eventId: string; preModeration: boolean }) {
  const [tab, setTab] = useState<Tab>(preModeration ? "pending" : "approved");
  const [photos, setPhotos] = useState<GalleryPhoto[]>([]);
  const [pendingCount, setPendingCount] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    admin.photos(eventId, tab).then(setPhotos).catch((e: unknown) => setError(String(e)));
    admin.photos(eventId, "pending").then((p) => setPendingCount(p.length)).catch(() => {});
  }, [eventId, tab]);

  useEffect(load, [load]);

  useLiveEvents(admin.streamUrl(eventId), (e) => {
    if (e.type === "photo.pending") {
      setPendingCount((n) => n + 1);
      if (tab === "pending") setPhotos((cur) => prependPhotos(cur, [e.photo]));
    }
    if (e.type === "photo.approved" && tab === "approved") setPhotos((cur) => prependPhotos(cur, [e.photo]));
    if (e.type === "photo.hidden" && tab !== "hidden") setPhotos((cur) => removePhoto(cur, e.id));
  }, load);

  async function act(photo: GalleryPhoto, action: "approve" | "hide") {
    setError(null);
    try {
      await (action === "approve" ? admin.approve(eventId, photo.id) : admin.hide(eventId, photo.id));
      setPhotos((cur) => removePhoto(cur, photo.id));
      if (tab === "pending") setPendingCount((n) => Math.max(0, n - 1));
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    }
  }

  return (
    <section className="card stack">
      <h2>Fotos</h2>
      <div className="tabs" role="tablist">
        {TABS.map((t) => (
          <button key={t.id} role="tab" aria-selected={tab === t.id} onClick={() => setTab(t.id)}>
            {t.label}
            {t.id === "pending" && pendingCount > 0 && <span className="badge">{pendingCount}</span>}
          </button>
        ))}
      </div>
      {error && <p role="alert">{error}</p>}
      {photos.length === 0 ? (
        <p className="muted">No hay fotos aquí.</p>
      ) : (
        <ul className="grid" aria-label="Fotos para moderar">
          {photos.map((p) => (
            <li key={p.id} className="moderate">
              <a href={p.displayUrl} target="_blank" rel="noreferrer">
                <img src={p.thumbUrl} alt={`Foto de ${p.guestName}`} loading="lazy" />
              </a>
              <span className="muted">{p.guestName}</span>
              <div className="row">
                {tab !== "approved" && <button onClick={() => void act(p, "approve")}>Publicar</button>}
                {tab !== "hidden" && <button onClick={() => void act(p, "hide")}>Ocultar</button>}
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
