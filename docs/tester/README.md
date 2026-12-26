# Tester de placas

`webcam-tester.html` es una página suelta que hace de frontend: inicia sesión, envía fotos a una cámara del
parqueadero (desde la webcam o desde un archivo) y muestra los eventos que llegan por WebSocket.

## Antes de abrirla

1. API en `http://localhost:8080` con un usuario creado (ver el [README](../../README.md)).
2. Sidecar OCR en marcha: `docker compose up -d --build ocr` (la primera construcción tarda: descarga los modelos). Si la
   API corre con `./mvnw`, pon `OCR_URL=http://localhost:8001` en el `.env` y reiníciala; en Docker ya lo encuentra.
3. Un parqueadero con al menos una cámara de tipo `ENTRADA` o `SALIDA`
   (`POST /api/parqueaderos/configuracion`, se puede probar desde Swagger UI).

## Abrirla

No funciona con `file://`: hay que servirla por HTTP.

```bash
cd docs/tester
python3 -m http.server 8000
# http://localhost:8000/webcam-tester.html
```

Para apuntar a otra API, cambia la constante `API` del propio HTML y añade tu origen a `APP_CORS_ALLOWED_ORIGINS`
(los orígenes `localhost` ya están permitidos).

## Endpoints que usa

| Método | Ruta | Para qué |
|---|---|---|
| `POST` | `/api/auth/login` | obtener el token |
| `GET` | `/api/parqueaderos` | elegir parqueadero |
| `GET` | `/api/parqueaderos/{id}/configuracion` | listar sus cámaras |
| `POST` | `/api/camaras/{id}/imagen` | enviar la foto |
| STOMP | `/ws` → `/topic/parqueadero/{id}` | eventos en vivo |

La página carga SockJS y STOMP desde jsDelivr, así que necesita conexión a internet.
