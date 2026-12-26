# Despliegue

El [`Dockerfile`](../Dockerfile) compila con el wrapper de Maven y deja una imagen con un JRE 21 que corre sin
privilegios en el puerto 8080.

```bash
docker build -t parqueaderos-api .
```

Necesita una base PostgreSQL con la extensión PostGIS, las [variables de entorno](configuracion.md) y un volumen en
`/app/images` para conservar las imágenes. El esquema y los datos base se aplican al arrancar.

El sidecar de placas tiene su propia imagen (`ocr/Dockerfile`) y la API lo busca en `OCR_URL`.

Para correrlo sin Docker hacen falta [uv](https://docs.astral.sh/uv/) y Python 3.11:

```bash
cd ocr
uv run uvicorn app:app --port 8001
```

El entorno ocupa alrededor de 1,4 GB (en Linux con CUDA, más) y el primer arranque descarga unos 140 MB de modelos
de PaddleOCR. Las versiones están fijadas en `ocr/uv.lock`.
