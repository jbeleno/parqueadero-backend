# Variables de entorno

Se leen del entorno o de un archivo `.env` en la raíz del proyecto (ver [`.env.example`](../.env.example)).

| Variable | Por defecto | Para qué |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/parqueaderos` | conexión JDBC |
| `DB_USERNAME` | `postgres` | usuario de la base |
| `DB_PASSWORD` | obligatoria | contraseña de la base |
| `JPA_DDL_AUTO` | `none` | qué hace Hibernate con el esquema; lo crean las migraciones, y con `validate` comprueba al arrancar que coincide |
| `JPA_SHOW_SQL` | `false` | imprime el SQL |
| `JWT_SECRET` | obligatoria | clave de firma en base64 (`openssl rand -base64 48`) |
| `JWT_ACCESS_EXP` | `3600000` | vida del access token (ms) |
| `JWT_REFRESH_EXP` | `604800000` | vida del refresh token (ms) |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.gmail.com` / `587` | servidor SMTP |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | vacías | credenciales SMTP; sin ellas no se envían los PIN |
| `PIN_EXPIRATION` | `15` | minutos de validez del PIN |
| `APP_IMAGES_DIR` | `/app/images` | carpeta de las imágenes de cámaras |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | orígenes permitidos, además de `localhost` en cualquier puerto |
| `WS_EXIGIR_SESION` | `false` | con `true`, `/ws` pide el JWT en la trama `CONNECT` (cabecera `Authorization: Bearer …`) y cada quien se suscribe solo a los parqueaderos que gestiona y a su cola |
| `INTENTOS_POR_MINUTO_IP` | `30` | peticiones por minuto y dirección a login, registro, PIN y contraseña; más, 429 |
| `OCR_ENABLED` | `true` | activa el cliente del sidecar OCR |
| `OCR_URL` | `http://ocr:8001` | dirección del sidecar |
| `OCR_TIMEOUT_MS` | `10000` | tiempo máximo de espera al sidecar |
| `PORT` | `8080` | puerto de la API |
| `MANAGEMENT_PORT` | `8081` | puerto de las métricas; no lo publiques |
| `APP_VERSION` | la que se dio al construir la imagen | la que responde `/api/health` |
| `TZ` | la del contenedor (UTC) | zona horaria de las fechas que se guardan y de los trabajos nocturnos |
