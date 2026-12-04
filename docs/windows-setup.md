# Arrancar Moments en Windows

Mientras llega el mini PC, Moments corre en tu PC con Docker Desktop. Las fotos se guardan directamente en la carpeta compartida del NAS UGREEN DH2300.

## 1. Preparar el NAS

1. En UGOS, crea una carpeta compartida llamada `moments`.
2. Crea un usuario `moments` con permiso de lectura y escritura **solo** en esa carpeta.
3. Activa SMB en los servicios de archivos y anota la IP del NAS (por ejemplo `192.168.1.50`). Conviene fijarla en el router.

## 2. Instalar Docker Desktop

1. Descarga Docker Desktop para Windows desde docker.com e instálalo con la opción **WSL 2** marcada.
2. Reinicia si lo pide y abre Docker Desktop hasta que diga "Engine running".
3. En Settings → General, activa "Start Docker Desktop when you sign in" para que arranque solo.

## 3. Descargar el proyecto

En PowerShell:

```powershell
git clone https://github.com/hect-toy/Moments-picture.git
cd Moments-picture
copy .env.example .env
notepad .env
```

En `.env` cambia las contraseñas y pon `NAS_HOST`, `NAS_SHARE`, `NAS_USER` y `NAS_PASSWORD` con los datos del paso 1. Pon también tu correo y una contraseña en `MOMENTS_ADMIN_EMAIL` y `MOMENTS_ADMIN_PASSWORD`: con ellos entras al panel en http://localhost:8080/admin.

## 4. Arrancar

```powershell
docker compose up -d --build
```

Abre http://localhost:8080 para ver la página de inicio con el estado del servidor, o http://localhost:8080/api/health. Debe responder:

```json
{"status":"ok","checks":{"database":"ok","storage":"ok"}}
```

Si `storage` dice `error`, revisa la IP, el usuario y la contraseña del NAS, y que el usuario tenga permiso de escritura.

**Probar sin NAS:** `docker compose -f docker-compose.yml -f docker-compose.local.yml up -d --build` guarda las fotos en `data\photos` dentro del proyecto.

## 5. Publicar en internet (Cloudflare Tunnel)

1. Necesitas un dominio gestionado en Cloudflare (cuenta gratuita).
2. En el panel de Cloudflare: Zero Trust → Networks → Tunnels → Create a tunnel → tipo "Cloudflared". Copia el token.
3. En la configuración del túnel añade un "Public hostname", por ejemplo `fotos.tudominio.com`, con servicio `http://web:80`.
4. Pega el token en `CLOUDFLARE_TUNNEL_TOKEN` dentro de `.env` y arranca con el perfil del túnel:

```powershell
docker compose --profile tunnel up -d
```

Ahora `https://fotos.tudominio.com/api/health` responde desde tu PC, sin abrir puertos en el router.

Para que los QR apunten al túnel, en `.env` pon `PUBLIC_URL=https://fotos.tudominio.com` y `SESSION_COOKIE_SECURE=true`, y vuelve a arrancar con `docker compose --profile tunnel up -d`.

## Detener

```powershell
docker compose --profile tunnel down
```

Los datos de la base de datos se conservan en un volumen de Docker y las fotos en el NAS.

## Cuando llegue el mini PC

1. En el PC: `docker compose exec postgres pg_dump -U moments moments > respaldo.sql`.
2. En el mini PC (Ubuntu Server 24.04 + Docker Engine): clonar el repositorio, copiar `.env` y arrancar.
3. Restaurar: `docker compose exec -T postgres psql -U moments moments < respaldo.sql`.
4. Detener Moments en el PC. El túnel pasa al mini PC solo con usar el mismo token.
