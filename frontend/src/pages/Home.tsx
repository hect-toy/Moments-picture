import { useEffect, useState } from "react";
import { Link } from "react-router";
import { fetchHealth, type Health } from "../api";

const LABELS: Record<string, string> = {
  database: "Base de datos",
  storage: "Carpeta de fotos (NAS)",
};

type State = { kind: "loading" } | { kind: "ready"; health: Health } | { kind: "error"; message: string };

export function Home() {
  const [state, setState] = useState<State>({ kind: "loading" });

  useEffect(() => {
    const controller = new AbortController();
    fetchHealth(controller.signal)
      .then((health) => setState({ kind: "ready", health }))
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        setState({ kind: "error", message: err instanceof Error ? err.message : String(err) });
      });
    return () => controller.abort();
  }, []);

  return (
    <main className="page">
      <h1>Moments</h1>
      <p className="lead">Comparte tus mejores momentos.</p>

      <p><Link to="/admin">Panel del organizador</Link></p>

      <section aria-labelledby="estado">
        <h2 id="estado">Estado del servidor</h2>
        {state.kind === "loading" && <p>Comprobando…</p>}
        {state.kind === "error" && <p role="alert">No se pudo contactar al servidor: {state.message}</p>}
        {state.kind === "ready" && (
          <ul className="checks">
            {Object.entries(state.health.checks).map(([name, check]) => (
              <li key={name} data-check={check}>
                <span>{LABELS[name] ?? name}</span>
                <strong>{check === "ok" ? "Bien" : "Con error"}</strong>
              </li>
            ))}
          </ul>
        )}
      </section>
    </main>
  );
}
