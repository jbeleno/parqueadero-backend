# Parqueaderos API

API REST para administrar parqueaderos: ocupación en tiempo real por WebSocket, tickets (manuales o por lectura de
placa), tarifas, facturación, caja y reportes. Proyecto académico de las pasantías en la Universidad Surcolombiana.

Java 21 · Spring Boot 4.2 · Spring Security con JWT · Hibernate Spatial · PostgreSQL + PostGIS · OpenAPI.

## Instalación

Requisitos: JDK 21, Docker con Compose y `openssl`. Maven no hace falta (viene `./mvnw`).

1. Clonar:

   ```bash
   git clone https://github.com/jbeleno/parqueadero-backend.git
   cd parqueadero-backend
   ```

2. Configurar. Crea el `.env`, añade tu clave JWT y una contraseña (8 caracteres o más, sin espacios) para tu usuario
   local:

   ```bash
   cp .env.example .env
   echo "JWT_SECRET=$(openssl rand -base64 48)" >> .env
   echo "DEV_USER_PASSWORD=$(openssl rand -hex 12)" >> .env
   ```

3. Levantar la base de datos y la API:

   ```bash
   docker compose up -d db
   ./mvnw spring-boot:run
   ```

4. En otra terminal, crear tu usuario (el correo es `DEV_USER_EMAIL` del `.env`, con rol `SUPER_ADMIN`):

   ```bash
   ./scripts/crear-usuario-dev.sh
   ```

5. Comprobar que funciona:

   ```bash
   curl http://localhost:8080/api/health
   set -a; . ./.env; set +a
   curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
        -d "{\"correo\":\"$DEV_USER_EMAIL\",\"password\":\"$DEV_USER_PASSWORD\"}"
   ```

   Swagger UI: <http://localhost:8080/swagger-ui.html>. Usa el `accessToken` de la respuesta como `Bearer`.

Para correr también la API en Docker: `docker compose up -d --build`.

El registro de cuentas y la recuperación de contraseña envían un PIN por correo: rellena `MAIL_USERNAME` y
`MAIL_PASSWORD` con una cuenta SMTP.

### Problemas típicos

| Síntoma | Solución |
|---|---|
| El puerto 5432 u 8080 está ocupado | cambia `DB_PORT` (y el puerto de `DB_URL`) o `PORT` en `.env` |
| `password authentication failed` | la base se creó con otra contraseña: `docker compose down -v` borra los datos y la recrea |
| La API no arranca: `Could not resolve placeholder` | falta `JWT_SECRET` o `DB_PASSWORD` en `.env` |
| El login responde error 500 | `JWT_SECRET` no es base64 o es demasiado corta |
| El registro responde `ERR_EMAIL_DELIVERY` | falta la configuración SMTP |
| 400 `ERR_MOTIVO_OBLIGATORIO` al escribir | falta la cabecera `X-Motivo-Operacion` (10 caracteres o más) |
| 403 sin cuerpo | la petición va sin token o con uno vencido |
| 403 `ERR_FORBIDDEN` | tu rol no alcanza o el dato no es tuyo |

## Usar la API

- Las respuestas van envueltas: `success`, `message`, `errorCode`, `data`, `errors`, `timestamp` (los nulos se omiten).
- El login usa el campo `correo`, no `email`.
- Roles: `USER`, `ADMIN`, `SUPER_ADMIN`, `ADMIN_PARQUEADERO`, `OPERARIO_CAJA`.
- Los listados largos aceptan `page` y `size` y dan el total en `X-Total-Count`; sin ellos llegan completos. Los de
  tickets, reservas, facturas y pagos se filtran además por `parqueaderoId` y `estado`.
- Con `Idempotency-Key` (una clave única por intento), repetir una entrada, un cobro o una recarga devuelve la primera
  respuesta en vez de hacerlo dos veces.
- Cada respuesta trae `X-Request-Id`: con ese id se busca en el log lo que pasó.
- WebSocket STOMP en `/ws` (SockJS), con los eventos en `/topic/parqueadero/{id}`.
- [Tester de placas](docs/tester/README.md): página para probar la lectura de placas con la webcam.

## Tests

```bash
./mvnw test
```

Las pruebas de integración arrancan la aplicación contra un PostGIS real y se omiten si no hay `DB_URL`. Con la base
de Compose en marcha:

```bash
set -a; . ./.env; set +a
./mvnw verify
```

`verify` comprueba además el estilo y la cobertura mínima. Las del lector de placas van aparte y necesitan
[uv](https://docs.astral.sh/uv/):

```bash
cd ocr
uv run --no-project --python 3.11 --with fastapi --with httpx2 --with python-multipart --with numpy \
       --with opencv-python-headless --with pytest pytest -q
```

El CI hace todo esto y construye la imagen, pero solo cuando se lanza a mano: en GitHub, *Actions* → *CI* →
*Run workflow*. Antes de subir un cambio, pasa las pruebas en local.

## Estructura

```
src/main/java/.../parqueaderos_api/   un paquete por funcionalidad
src/main/resources/db/migration/      esquema y datos de partida (Flyway)
ocr/                                  sidecar Python de lectura de placas (YOLO + PaddleOCR)
scripts/                              usuario de desarrollo
docs/                                 arquitectura, configuración, despliegue y tester
```

Más: [arquitectura](docs/arquitectura.md) · [variables de entorno](docs/configuracion.md) ·
[despliegue](docs/despliegue.md).
