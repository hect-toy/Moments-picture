import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router";
import { admin, type EventDetail } from "../api";
import { ModerationSection } from "./ModerationSection";

export function EventDetailPage() {
  const { id = "" } = useParams();
  const [event, setEvent] = useState<EventDetail | null>(null);
  const [error, setError] = useState<string | null>(null);

  const reload = useCallback(() => {
    admin.event(id).then(setEvent).catch((e: unknown) => setError(e instanceof Error ? e.message : String(e)));
  }, [id]);

  useEffect(reload, [reload]);

  if (error) return <main className="page"><p role="alert">{error}</p></main>;
  if (!event) return <main className="page"><p>Cargando…</p></main>;

  return (
    <main className="page stack">
      <Link to="/admin">← Mis eventos</Link>
      <h1>{event.name}</h1>
      <p className="muted">
        {event.guestCount} {event.guestCount === 1 ? "invitado" : "invitados"} · {event.photoCount}{" "}
        {event.photoCount === 1 ? "foto" : "fotos"} · moderación {event.moderation === "pre" ? "previa" : "posterior"}
      </p>

      <section className="card stack qr">
        <h2>QR para los invitados</h2>
        <img src={admin.qrUrl(event.id)} alt={`Código QR para ${event.guestUrl}`} width={240} height={240} />
        <a href={event.guestUrl} target="_blank" rel="noreferrer">{event.guestUrl}</a>
        <a className="button" href={admin.qrUrl(event.id)} download={`qr-${event.slug}.svg`}>Descargar QR</a>
        <a href={`/e/${event.slug}/galeria`} target="_blank" rel="noreferrer">Ver galería pública</a>
      </section>

      <ModerationSection eventId={event.id} preModeration={event.moderation === "pre"} />
      <AlbumsSection event={event} onChange={reload} />
      <ChallengesSection event={event} onChange={reload} />
    </main>
  );
}

function AlbumsSection({ event, onChange }: { event: EventDetail; onChange: () => void }) {
  const [name, setName] = useState("");
  async function add(e: FormEvent) {
    e.preventDefault();
    await admin.addAlbum(event.id, name.trim());
    setName("");
    onChange();
  }
  return (
    <section className="card stack">
      <h2>Álbumes</h2>
      {event.albums.length === 0 ? (
        <p className="muted">Sin álbumes: todas las fotos van al general.</p>
      ) : (
        <ul className="list">{event.albums.map((a) => <li key={a.id}>{a.name}</li>)}</ul>
      )}
      <form className="row" onSubmit={add}>
        <input aria-label="Nombre del álbum" value={name} onChange={(e) => setName(e.target.value)} maxLength={60} placeholder="Pista de baile" />
        <button disabled={!name.trim()}>Agregar</button>
      </form>
    </section>
  );
}

function ChallengesSection({ event, onChange }: { event: EventDetail; onChange: () => void }) {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  async function add(e: FormEvent) {
    e.preventDefault();
    await admin.addChallenge(event.id, title.trim(), description.trim());
    setTitle("");
    setDescription("");
    onChange();
  }
  return (
    <section className="card stack">
      <h2>Retos</h2>
      {event.challenges.length === 0 ? (
        <p className="muted">Sin retos todavía.</p>
      ) : (
        <ul className="list">
          {event.challenges.map((c) => (
            <li key={c.id}>
              <span>{c.title}{c.description && <span className="muted"> · {c.description}</span>}</span>
              <label className="toggle">
                <input
                  type="checkbox"
                  checked={c.active}
                  onChange={async (e) => {
                    await admin.setChallengeActive(event.id, c.id, e.target.checked);
                    onChange();
                  }}
                />
                Activo
              </label>
            </li>
          ))}
        </ul>
      )}
      <form className="stack" onSubmit={add}>
        <input aria-label="Título del reto" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={80} placeholder="Selfie con los novios" />
        <input aria-label="Descripción del reto" value={description} onChange={(e) => setDescription(e.target.value)} maxLength={300} placeholder="Descripción (opcional)" />
        <button disabled={!title.trim()}>Agregar reto</button>
      </form>
    </section>
  );
}
