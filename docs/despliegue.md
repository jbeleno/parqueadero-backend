# Despliegue

El [`Dockerfile`](../Dockerfile) compila con el wrapper de Maven y deja una imagen con un JRE 21 que corre sin
privilegios en el puerto 8080.

```bash
docker build --build-arg VERSION=$(git rev-parse --short HEAD) -t parqueaderos-api .
```

Necesita una base PostgreSQL con la extensión PostGIS, las [variables de entorno](configuracion.md) y un volumen en
`/app/images` para conservar las imágenes. Va con una sola instancia.

`GET /api/health` dice qué versión está corriendo.

## Esquema

Las migraciones se aplican al arrancar. Una base creada por una versión anterior a Flyway se marca con la versión 1 y
recibe solo lo que le falta; no hace falta pasar por versiones intermedias. Haz una copia antes de la primera vez.

- `btree_gist` se instala sola si el usuario de la base puede crear extensiones de confianza. Si no puede, o si ya hay
  reservas futuras que se solapan, el solape lo sigue impidiendo la aplicación y el log lo avisa.
- `DB: Hay …` en el log son datos anteriores que no cumplen una restricción nueva: la migración termina igual. En las
  claves ajenas lo nuevo sí se comprueba; en las fechas al revés, solo lo comprueba la aplicación.
- La versión anterior de la imagen arranca sobre el esquema nuevo: todo lo que se añade es opcional para ella.

## Métricas y registros

En `MANAGEMENT_PORT` (8081) están `/actuator/health`, `/actuator/metrics` y `/actuator/prometheus`, sin contraseña: ese
puerto es para la red interna y no se publica. Cada petición lleva un id que sale en la cabecera `X-Request-Id` y entre
corchetes en cada línea del log; si el proxy ya manda uno, se respeta.

`/actuator/health` mira la base y el disco, no el correo: sin SMTP la API sigue sirviendo, y lo que falla es el registro
y la recuperación de contraseña (`ERR_EMAIL_DELIVERY`).

El límite de intentos usa la primera dirección de `X-Forwarded-For`: el proxy de delante tiene que ponerla él y no
dejar pasar la que mande el cliente.

## Lector de placas

Tiene su propia imagen (`ocr/Dockerfile`) y la API lo busca en `OCR_URL`.

Para correrlo sin Docker hacen falta [uv](https://docs.astral.sh/uv/) y Python 3.11:

```bash
cd ocr
uv run uvicorn app:app --port 8001
```

El entorno ocupa alrededor de 1,4 GB (en Linux con CUDA, más) y el primer arranque descarga unos 140 MB de modelos
de PaddleOCR. Las versiones están fijadas en `ocr/uv.lock`.
