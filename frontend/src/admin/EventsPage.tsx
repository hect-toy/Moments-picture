import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router";
import { admin, auth, type EventSummary, type Moderation } from "../api";
import { useAuth } from "./AuthContext";

export function EventsPage() {
  const { me, setMe } = useAuth();
  const navigate = useNavigate();
  const [events, setEvents] = useState<EventSummary[] | null>(null);
  const [name, setName] = useState("");
  const [moderation, setModeration] = useState<Moderation>("post");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    admin.events().then(setEvents).catch((e: unknown) => setError(String(e)));
  }, []);

  async function create(e: FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      const created = await admin.createEvent({ name: name.trim(), startsAt: null, endsAt: null, moderation });
      navigate(`/admin/eventos/${created.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err));
    }
  }

  async function logout() {
    await auth.logout();
    setMe(null);
  }

  return (
    <main className="page stack">
      <header className="row">
        <h1>Mis eventos</h1>
        <button className="link" onClick={logout}>Salir ({me?.name})</button>
      </header>

      <form className="card stack" onSubmit={create}>
        <h2>Nuevo evento</h2>
        <label className="field">
          <span>Nombre</span>
          <input value={name} onChange={(e) => setName(e.target.value)} maxLength={120} required placeholder="Boda de Ana y Luis" />
        </label>
        <label className="field">
          <span>Moderación</span>
          <select value={moderation} onChange={(e) => setModeration(e.target.value as Moderation)}>
            <option value="post">Mostrar al instante y ocultar si hace falta</option>
            <option value="pre">Aprobar cada foto antes de mostrarla</option>
          </select>
        </label>
        {error && <p role="alert">{error}</p>}
        <button className="primary" disabled={!name.trim()}>Crear evento</button>
      </form>

      {events === null ? (
        <p>Cargando…</p>
      ) : events.length === 0 ? (
        <p className="muted">Todavía no hay eventos.</p>
      ) : (
        <ul className="list">
          {events.map((ev) => (
            <li key={ev.id}>
              <Link to={`/admin/eventos/${ev.id}`}>{ev.name}</Link>
              <span className="muted">/e/{ev.slug}</span>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
