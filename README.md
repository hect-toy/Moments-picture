# Moments

App para compartir fotos de eventos: los invitados suben fotos con un QR, hay retos y álbumes, y las fotos se ven en tiempo real en pantallas y paneles. Las fotos se guardan en un NAS propio.

El plan completo (arquitectura, hardware y fases) está en el documento del proyecto.

## Estructura

| Carpeta | Qué es |
| --- | --- |
| `backend/` | API en Java 21 + Spring Boot 4 (Maven). Base de datos PostgreSQL con migraciones Flyway |
| `frontend/` | Web en TypeScript + React + Vite: invitados, panel del organizador y reproductor de pantallas |
| `infra/Caddyfile` | Sirve la web y reenvía `/api` al backend |
| `docker-compose.yml` | PostgreSQL, backend, web y (opcional) Cloudflare Tunnel; fotos en el NAS por SMB |
| `docs/` | Guías de instalación |

## Arrancar con Docker

- **Windows (tu PC por ahora):** sigue [docs/windows-setup.md](docs/windows-setup.md).
- **Mini PC con Ubuntu (más adelante):** los mismos comandos, con Docker Engine en lugar de Docker Desktop.

## Desarrollo

Requisitos: Java 21 (Eclipse Temurin), Node.js 22, pnpm 10 (`corepack enable`) y Docker (las pruebas del backend levantan PostgreSQL con Testcontainers).

Backend (en `backend/`; en Windows usa `mvnw.cmd`):

```bash
./mvnw verify            # compila y ejecuta las pruebas
./mvnw spring-boot:run   # API en http://localhost:8080 (necesita PostgreSQL; ver docker-compose)
```

Frontend (en `frontend/`):

```bash
pnpm install
pnpm dev         # web en http://localhost:5173, reenvía /api al backend
pnpm test        # pruebas
pnpm typecheck   # tipos
```

Base de datos para desarrollar: `docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d postgres`. El backend usa por defecto `localhost:5432`, base `moments`; si cambiaste el usuario o la contraseña en `.env`, exporta `DATABASE_USER` y `DATABASE_PASSWORD`.
