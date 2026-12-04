import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { afterEach, describe, expect, it, vi } from "vitest";
import { GalleryPage } from "./GalleryPage";

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

/** EventSource falso para disparar avisos en vivo desde la prueba. */
class FakeSource {
  static last: FakeSource | null = null;
  listeners = new Map<string, (m: MessageEvent<string>) => void>();
  constructor(readonly url: string) { FakeSource.last = this; }
  addEventListener(type: string, fn: (m: MessageEvent<string>) => void) { this.listeners.set(type, fn); }
  close() {}
  emit(type: string, data: unknown) {
    this.listeners.get(type)?.(new MessageEvent(type, { data: JSON.stringify(data) }));
  }
}

const photo = (id: string, guestName: string) => ({
  id, guestName, albumId: null, challengeId: null, width: 4, height: 3,
  createdAt: "2026-12-04T20:00:00Z", thumbUrl: `/t/${id}.jpg`, displayUrl: `/d/${id}.jpg`,
});

afterEach(() => vi.unstubAllGlobals());

describe("GalleryPage", () => {
  it("muestra las fotos y agrega las nuevas en vivo", async () => {
    vi.stubGlobal("EventSource", FakeSource);
    vi.stubGlobal("fetch", vi.fn(async (url: string) => {
      if (url === "/api/events/abc23456") return json({ slug: "abc23456", name: "Boda", albums: [], challenges: [] });
      if (url === "/api/events/abc23456/gallery") return json([photo("a", "Ana")]);
      return json({}, 500);
    }));

    render(
      <MemoryRouter initialEntries={["/e/abc23456/galeria"]}>
        <Routes><Route path="/e/:slug/galeria" element={<GalleryPage />} /></Routes>
      </MemoryRouter>,
    );

    expect(await screen.findByRole("button", { name: "Foto de Ana" })).toBeInTheDocument();
    expect(FakeSource.last?.url).toBe("/api/events/abc23456/stream");

    FakeSource.last!.emit("photo.approved", photo("b", "Beto"));
    expect(await screen.findByRole("button", { name: "Foto de Beto" })).toBeInTheDocument();

    FakeSource.last!.emit("photo.hidden", { id: "a" });
    await vi.waitFor(() => expect(screen.queryByRole("button", { name: "Foto de Ana" })).toBeNull());
  });
});
