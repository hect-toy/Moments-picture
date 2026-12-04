import { useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router";
import { ApiError, guest, uploadPhoto, type PublicEvent } from "../api";
import { load, save } from "../lib/storage";
import { runQueue, type QueueItem } from "./uploadQueue";

type Session = { token: string; displayName: string };

const sessionKey = (slug: string) => `moments.guest.${slug}`;

function readSession(slug: string): Session | null {
  const raw = load(sessionKey(slug));
  if (!raw) return null;
  try {
    return JSON.parse(raw) as Session;
  } catch {
    return null;
  }
}

export function GuestPage() {
  const { slug = "" } = useParams();
  const [event, setEvent] = useState<PublicEvent | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [session, setSession] = useState<Session | null>(() => readSession(slug));

  useEffect(() => {
    guest
      .event(slug)
      .then(setEvent)
      .catch((e: unknown) =>
        setError(e instanceof ApiError && e.status === 404 ? "No encontramos este evento. Revisa el QR." : String(e)),
      );
  }, [slug]);

  if (error) return <main className="page"><p role="alert">{error}</p></main>;
  if (!event) return <main className="page"><p>Cargando…</p></main>;

  return (
    <main className="page">
      <h1>{event.name}</h1>
      <Link to={`/e/${slug}/galeria`}>Ver las fotos del evento</Link>
      {session ? (
        <Uploader event={event} session={session} />
      ) : (
        <JoinForm
          slug={slug}
          onJoined={(s) => {
            save(sessionKey(slug), JSON.stringify(s));
            setSession(s);
          }}
        />
      )}
    </main>
  );
}

function JoinForm({ slug, onJoined }: { slug: string; onJoined: (s: Session) => void }) {
  const [name, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const joined = await guest.join(slug, name.trim());
      onJoined({ token: joined.token, displayName: joined.displayName });
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <p className="lead">Comparte tus fotos del evento. Solo necesitamos tu nombre.</p>
      <label className="field">
        <span>Tu nombre</span>
        <input value={name} onChange={(e) => setName(e.target.value)} maxLength={40} required autoComplete="name" />
      </label>
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy || !name.trim()}>
        {busy ? "Entrando…" : "Entrar"}
      </button>
    </form>
  );
}

function Uploader({ event, session }: { event: PublicEvent; session: Session }) {
  const [albumId, setAlbumId] = useState("");
  const [challengeId, setChallengeId] = useState("");
  const [items, setItems] = useState<QueueItem<File>[]>([]);
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState<number | null>(null);

  useEffect(() => {
    guest.mine(event.slug, session.token).then((p) => setSent(p.length)).catch(() => setSent(null));
  }, [event.slug, session.token]);

  async function upload(files: File[]) {
    if (files.length === 0) return;
    setBusy(true);
    const result = await runQueue(
      files,
      (file, onProgress) =>
        uploadPhoto(event.slug, session.token, file, {
          albumId: albumId || undefined,
          challengeId: challengeId || undefined,
        }, onProgress),
      setItems,
    );
    const ok = result.filter((i) => i.state.kind === "done").length;
    setSent((n) => (n ?? 0) + ok);
    setBusy(false);
  }

  return (
    <section className="stack">
      <p className="lead">
        Hola, {session.displayName}.{sent !== null && sent > 0 && ` Has compartido ${sent} ${sent === 1 ? "foto" : "fotos"}.`}
      </p>

      {event.albums.length > 0 && (
        <label className="field">
          <span>Álbum</span>
          <select value={albumId} onChange={(e) => setAlbumId(e.target.value)}>
            <option value="">General</option>
            {event.albums.map((a) => (
              <option key={a.id} value={a.id}>{a.name}</option>
            ))}
          </select>
        </label>
      )}

      {event.challenges.length > 0 && (
        <fieldset className="field">
          <legend>Retos (opcional)</legend>
          <div className="chips">
            {event.challenges.map((c) => (
              <button
                key={c.id}
                type="button"
                className="chip"
                aria-pressed={challengeId === c.id}
                onClick={() => setChallengeId((cur) => (cur === c.id ? "" : c.id))}
                title={c.description ?? undefined}
              >
                {c.title}
              </button>
            ))}
          </div>
        </fieldset>
      )}

      <label className={`upload-button primary${busy ? " disabled" : ""}`}>
        <input
          type="file"
          accept="image/*"
          multiple
          disabled={busy}
          onChange={(e) => {
            const files = Array.from(e.target.files ?? []);
            e.target.value = "";
            void upload(files);
          }}
        />
        {busy ? "Subiendo…" : "Elegir o tomar fotos"}
      </label>

      {items.length > 0 && (
        <ul className="queue" aria-label="Fotos en subida">
          {items.map((item) => (
            <li key={item.id} data-state={item.state.kind}>
              <span className="name">{item.file.name}</span>
              <QueueStatus item={item} />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function QueueStatus({ item }: { item: QueueItem<File> }) {
  switch (item.state.kind) {
    case "waiting":
      return <span>En espera</span>;
    case "uploading":
      return <progress max={1} value={item.state.progress} aria-label={`Subiendo ${item.file.name}`} />;
    case "done":
      return <strong className="ok">Lista</strong>;
    case "failed":
      return <strong className="error">{item.state.message}</strong>;
  }
}
