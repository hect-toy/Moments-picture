# Moments

App para compartir fotos de eventos: los invitados suben fotos con un QR, hay retos y álbumes, y las fotos se ven en tiempo real en marcos digitales. Las fotos se guardan en un NAS propio.

El plan completo (arquitectura, hardware y fases) está en el documento del proyecto. Este repositorio está en la **fase 0: base**.

## Qué hay ahora

| Pieza | Qué hace |
| --- | --- |
| `apps/api` | API en Node.js + Fastify. Por ahora solo `/api/health`, que comprueba base de datos, Redis y la carpeta de fotos |
| `docker-compose.yml` | PostgreSQL, Redis, API, Caddy y (opcional) Cloudflare Tunnel |
| `infra/Caddyfile` | Proxy interno |
| `.github/workflows/ci.yml` | Pruebas y construcción de la imagen en cada pull request |

## Arrancar

- **Windows (tu PC por ahora):** sigue [docs/windows-setup.md](docs/windows-setup.md).
- **Mini PC con Ubuntu (más adelante):** lo mismo, sin Docker Desktop: instala Docker Engine y usa los mismos comandos.

## Desarrollo

Requisitos: Node.js 22 y pnpm 10 (`corepack enable`).

```bash
pnpm install
pnpm test        # pruebas
pnpm typecheck   # tipos
pnpm dev         # API en http://localhost:3000
```
