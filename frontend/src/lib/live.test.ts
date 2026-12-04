import { describe, expect, it } from "vitest";
import type { GalleryPhoto } from "../api";
import { prependPhotos, removePhoto } from "./live";

const photo = (id: string): GalleryPhoto => ({
  id, guestName: "Ana", albumId: null, challengeId: null, width: 4, height: 3,
  createdAt: "2026-12-04T20:00:00Z", thumbUrl: `/t/${id}`, displayUrl: `/d/${id}`,
});

describe("prependPhotos", () => {
  it("pone las nuevas arriba y no duplica", () => {
    const list = [photo("b"), photo("a")];
    expect(prependPhotos(list, [photo("c"), photo("b")]).map((p) => p.id)).toEqual(["c", "b", "a"]);
  });
  it("devuelve la misma lista si no hay nada nuevo", () => {
    const list = [photo("a")];
    expect(prependPhotos(list, [photo("a")])).toBe(list);
  });
});

describe("removePhoto", () => {
  it("quita la foto oculta", () => {
    expect(removePhoto([photo("a"), photo("b")], "a").map((p) => p.id)).toEqual(["b"]);
  });
});
