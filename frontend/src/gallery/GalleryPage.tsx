import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import { ApiError, guest, type GalleryPhoto, type PublicEvent } from "../api";
import { prependPhotos, removePhoto, useLiveEvents } from "../lib/live";

const PAGE = 60;

/** Galería pública del evento. Las fotos nuevas aparecen arriba en cuanto se aprueban. */
export function GalleryPage() {
  const { slug = "" } = useParams();
  const [event, setEvent] = useState<PublicEvent | null>(null);
  const [photos, setPhotos] = useState<GalleryPhoto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [open, setOpen] = useState<GalleryPhoto | null>(null);

  useEffect(() => {
    Promise.all([guest.event(slug), guest.gallery(slug)])
      .then(([e, first]) => {
        setEvent(e);
        setPhotos(first);
        setHasMore(first.length === PAGE);
      })
      .catch((e: unknown) =>
        setError(e instanceof ApiError && e.status === 404 ? "No encontramos este evento. Revisa el QR." : String(e)),
      );
  }, [slug]);

  const catchUp = useCallback(() => {
    guest.gallery(slug).then((latest) => setPhotos((cur) => prependPhotos(cur, latest))).catch(() => {});
  }, [slug]);

  useLiveEvents(event ? guest.streamUrl(slug) : null, (e) => {
    if (e.type === "photo.approved") setPhotos((cur) => prependPhotos(cur, [e.photo]));
    if (e.type === "photo.hidden") {
      setPhotos((cur) => removePhoto(cur, e.id));
      setOpen((cur) => (cur?.id === e.id ? null : cur));
    }
  }, catchUp);

  async function loadMore() {
    const last = photos.at(-1);
    if (!last) return;
    setLoadingMore(true);
    try {
      const next = await guest.gallery(slug, { beforeTime: last.createdAt, beforeId: last.id });
      setPhotos((cur) => [...cur, ...next.filter((p) => !cur.some((c) => c.id === p.id))]);
      setHasMore(next.length === PAGE);
    } finally {
      setLoadingMore(false);
    }
  }

  if (error) return <main className="page"><p role="alert">{error}</p></main>;
  if (!event) return <main className="page"><p>Cargando…</p></main>;

  return (
    <main className="page wide stack">
      <header className="row spread">
        <h1>{event.name}</h1>
        <Link className="button" to={`/e/${slug}`}>Subir fotos</Link>
      </header>
      {photos.length === 0 ? (
        <p className="muted">Todavía no hay fotos. ¡Sé el primero en compartir una!</p>
      ) : (
        <ul className="grid" aria-label="Fotos del evento">
          {photos.map((p) => (
            <li key={p.id}>
              <button type="button" className="tile" onClick={() => setOpen(p)} aria-label={`Foto de ${p.guestName}`}>
                <img src={p.thumbUrl} alt="" loading="lazy" />
              </button>
            </li>
          ))}
        </ul>
      )}
      {hasMore && (
        <button onClick={() => void loadMore()} disabled={loadingMore}>
          {loadingMore ? "Cargando…" : "Ver más"}
        </button>
      )}
      {open && (
        <div className="viewer" role="dialog" aria-label={`Foto de ${open.guestName}`} onClick={() => setOpen(null)}>
          <img src={open.displayUrl} alt={`Foto de ${open.guestName}`} />
          <p>{open.guestName}</p>
        </div>
      )}
    </main>
  );
}
