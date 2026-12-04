import { render as rtlRender, screen } from "@testing-library/react";
import type { ReactElement } from "react";
import { MemoryRouter } from "react-router";
import { afterEach, describe, expect, it, vi } from "vitest";
import { Home } from "./Home";

function mockFetch(status: number, body: unknown) {
  vi.stubGlobal("fetch", vi.fn(async () => new Response(JSON.stringify(body), { status })));
}

afterEach(() => vi.unstubAllGlobals());

const render = (ui: ReactElement) => rtlRender(<MemoryRouter>{ui}</MemoryRouter>);

describe("Home", () => {
  it("muestra el estado de cada comprobación", async () => {
    mockFetch(200, { status: "ok", checks: { database: "ok", storage: "ok" } });
    render(<Home />);
    expect(await screen.findByText("Base de datos")).toBeInTheDocument();
    expect(screen.getByText("Carpeta de fotos (NAS)")).toBeInTheDocument();
    expect(screen.getAllByText("Bien")).toHaveLength(2);
  });

  it("muestra qué falla cuando el servidor responde 503", async () => {
    mockFetch(503, { status: "degraded", checks: { database: "ok", storage: "error" } });
    render(<Home />);
    expect(await screen.findByText("Con error")).toBeInTheDocument();
  });

  it("avisa si el servidor no responde", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => { throw new Error("sin conexión"); }));
    render(<Home />);
    expect(await screen.findByRole("alert")).toHaveTextContent("sin conexión");
  });
});
