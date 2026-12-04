import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { GuestPage } from "./GuestPage";

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/e/:slug" element={<GuestPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

const event = {
  slug: "abc23456",
  name: "Boda de Ana y Luis",
  albums: [{ id: "al1", name: "Pista de baile" }],
  challenges: [{ id: "ch1", title: "Selfie con los novios", description: null, active: true }],
};

beforeEach(() => localStorage.clear());
afterEach(() => vi.unstubAllGlobals());

describe("GuestPage", () => {
  it("pide el nombre, entra y muestra los álbumes y retos", async () => {
    const fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
      if (url === "/api/events/abc23456") return json(event);
      if (url === "/api/events/abc23456/guests" && init?.method === "POST") {
        return json({ guestId: "g1", displayName: "Tía Carmen", token: "tok" }, 201);
      }
      if (url === "/api/events/abc23456/photos/mine") return json([]);
      return json({ detail: "no esperado" }, 500);
    });
    vi.stubGlobal("fetch", fetchMock);

    renderAt("/e/abc23456");
    expect(await screen.findByRole("heading", { name: "Boda de Ana y Luis" })).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Tu nombre"), { target: { value: "Tía Carmen" } });
    fireEvent.click(screen.getByRole("button", { name: "Entrar" }));

    expect(await screen.findByText(/Hola, Tía Carmen/)).toBeInTheDocument();
    expect(screen.getByRole("option", { name: "Pista de baile" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Selfie con los novios" })).toHaveAttribute("aria-pressed", "false");
    expect(JSON.parse(localStorage.getItem("moments.guest.abc23456")!)).toEqual({ token: "tok", displayName: "Tía Carmen" });
  });

  it("recuerda al invitado al volver a abrir el enlace", async () => {
    localStorage.setItem("moments.guest.abc23456", JSON.stringify({ token: "tok", displayName: "Pepe" }));
    vi.stubGlobal("fetch", vi.fn(async (url: string) =>
      url.endsWith("/photos/mine") ? json([{ id: "p1" }, { id: "p2" }]) : json(event)));
    renderAt("/e/abc23456");
    expect(await screen.findByText(/Has compartido 2 fotos/)).toBeInTheDocument();
  });

  it("avisa si el evento no existe", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => json({ detail: "Evento no encontrado" }, 404)));
    renderAt("/e/zzzzzzzz");
    expect(await screen.findByRole("alert")).toHaveTextContent("No encontramos este evento");
  });
});
