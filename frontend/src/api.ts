export type Check = "ok" | "error";

export interface Health {
  status: "ok" | "degraded";
  checks: Record<string, Check>;
}

export type Moderation = "pre" | "post";
export type PhotoStatus = "processing" | "pending" | "approved" | "hidden" | "failed";

export interface Album { id: string; name: string }
export interface Challenge { id: string; title: string; description: string | null; active: boolean }

export interface EventSummary {
  id: string;
  slug: string;
  name: string;
  startsAt: string | null;
  endsAt: string | null;
  moderation: Moderation;
}

export interface EventDetail extends EventSummary {
  guestUrl: string;
  guestCount: number;
  photoCount: number;
  albums: Album[];
  challenges: Challenge[];
}

export interface PublicEvent { slug: string; name: string; albums: Album[]; challenges: Challenge[] }
export interface Me { id: string; email: string; name: string }
export interface Joined { guestId: string; displayName: string; token: string }
export interface GalleryPhoto {
  id: string;
  guestName: string;
  albumId: string | null;
  challengeId: string | null;
  width: number | null;
  height: number | null;
  createdAt: string;
  thumbUrl: string;
  displayUrl: string;
}

export interface PageCursor { beforeTime: string; beforeId: string }

function pageQuery(params: Record<string, string | undefined>): string {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v) q.set(k, v);
  const s = q.toString();
  return s ? `?${s}` : "";
}

export interface PhotoView { id: string; status: PhotoStatus; albumId: string | null; challengeId: string | null; createdAt: string }

/** Error de la API con el mensaje que manda el servidor (ProblemDetail.detail). */
export class ApiError extends Error {
  constructor(readonly status: number, message: string) {
    super(message);
  }
}

async function errorFrom(res: Response): Promise<ApiError> {
  let message = `El servidor respondió ${res.status}`;
  try {
    const body = (await res.json()) as { detail?: string };
    if (body.detail) message = body.detail;
  } catch {
    // sin cuerpo JSON
  }
  return new ApiError(res.status, message);
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && typeof init.body === "string") headers.set("Content-Type", "application/json");
  const res = await fetch(path, { ...init, headers, credentials: "same-origin" });
  if (!res.ok) throw await errorFrom(res);
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export async function fetchHealth(signal?: AbortSignal): Promise<Health> {
  const res = await fetch("/api/health", { signal });
  // 503 también trae el detalle de qué falla.
  if (res.status !== 200 && res.status !== 503) {
    throw new Error(`El servidor respondió ${res.status}`);
  }
  return (await res.json()) as Health;
}

export const auth = {
  login: (email: string, password: string) =>
    request<Me>("/api/auth/login", { method: "POST", body: JSON.stringify({ email, password }) }),
  logout: () => request<void>("/api/auth/logout", { method: "POST" }),
  me: () => request<Me>("/api/auth/me"),
};

export interface EventInput { name: string; startsAt: string | null; endsAt: string | null; moderation: Moderation }

export const admin = {
  events: () => request<EventSummary[]>("/api/admin/events"),
  event: (id: string) => request<EventDetail>(`/api/admin/events/${id}`),
  createEvent: (input: EventInput) =>
    request<EventDetail>("/api/admin/events", { method: "POST", body: JSON.stringify(input) }),
  addAlbum: (id: string, name: string) =>
    request<Album>(`/api/admin/events/${id}/albums`, { method: "POST", body: JSON.stringify({ name }) }),
  addChallenge: (id: string, title: string, description: string) =>
    request<Challenge>(`/api/admin/events/${id}/challenges`, {
      method: "POST",
      body: JSON.stringify({ title, description }),
    }),
  setChallengeActive: (id: string, challengeId: string, active: boolean) =>
    request<Challenge>(`/api/admin/events/${id}/challenges/${challengeId}`, {
      method: "PATCH",
      body: JSON.stringify({ active }),
    }),
  qrUrl: (id: string) => `/api/admin/events/${id}/qr.svg`,
  photos: (id: string, status: PhotoStatus, cursor?: PageCursor) =>
    request<GalleryPhoto[]>(`/api/admin/events/${id}/photos${pageQuery({ status, ...cursor })}`),
  approve: (id: string, photoId: string) =>
    request<GalleryPhoto>(`/api/admin/events/${id}/photos/${photoId}/approve`, { method: "POST" }),
  hide: (id: string, photoId: string) =>
    request<GalleryPhoto>(`/api/admin/events/${id}/photos/${photoId}/hide`, { method: "POST" }),
  streamUrl: (id: string) => `/api/admin/events/${id}/stream`,
};

export const guest = {
  event: (slug: string) => request<PublicEvent>(`/api/events/${encodeURIComponent(slug)}`),
  join: (slug: string, displayName: string) =>
    request<Joined>(`/api/events/${encodeURIComponent(slug)}/guests`, {
      method: "POST",
      body: JSON.stringify({ displayName }),
    }),
  mine: (slug: string, token: string) =>
    request<PhotoView[]>(`/api/events/${encodeURIComponent(slug)}/photos/mine`, {
      headers: { "X-Guest-Token": token },
    }),
  gallery: (slug: string, cursor?: PageCursor) =>
    request<GalleryPhoto[]>(`/api/events/${encodeURIComponent(slug)}/gallery${pageQuery({ ...cursor })}`),
  streamUrl: (slug: string) => `/api/events/${encodeURIComponent(slug)}/stream`,
};

export interface UploadOptions { albumId?: string; challengeId?: string }

/** Sube una foto con progreso. Usa XMLHttpRequest porque fetch no informa el avance de la subida. */
export function uploadPhoto(
  slug: string,
  token: string,
  file: File,
  options: UploadOptions,
  onProgress: (fraction: number) => void,
): Promise<PhotoView> {
  return new Promise((resolve, reject) => {
    const form = new FormData();
    form.append("file", file);
    const params = new URLSearchParams();
    if (options.albumId) params.set("albumId", options.albumId);
    if (options.challengeId) params.set("challengeId", options.challengeId);
    const query = params.toString();

    const xhr = new XMLHttpRequest();
    xhr.open("POST", `/api/events/${encodeURIComponent(slug)}/photos${query ? `?${query}` : ""}`);
    xhr.setRequestHeader("X-Guest-Token", token);
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onProgress(e.loaded / e.total);
    };
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(JSON.parse(xhr.responseText) as PhotoView);
        return;
      }
      let message = `El servidor respondió ${xhr.status}`;
      try {
        const body = JSON.parse(xhr.responseText) as { detail?: string };
        if (body.detail) message = body.detail;
      } catch {
        // sin cuerpo JSON
      }
      reject(new ApiError(xhr.status, message));
    };
    xhr.onerror = () => reject(new ApiError(0, "Sin conexión"));
    xhr.send(form);
  });
}
