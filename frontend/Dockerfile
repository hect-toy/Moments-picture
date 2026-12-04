# Construye la web y la sirve con Caddy, que también hace de proxy hacia el backend.
# Se construye desde la raíz del repositorio: docker build -f frontend/Dockerfile .
FROM node:22-alpine AS build
RUN corepack enable
WORKDIR /src
COPY frontend/package.json frontend/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY frontend .
RUN pnpm build

FROM caddy:2-alpine
COPY infra/Caddyfile /etc/caddy/Caddyfile
COPY --from=build /src/dist /srv
