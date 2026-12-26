# Arquitectura

Una API de Spring Boot con su base PostGIS y, aparte, un servicio en Python que lee placas. Una sola instancia: la
cuenta de peticiones por dirección y los avisos por WebSocket viven en memoria.

```mermaid
flowchart LR
  cliente[Front] -- "HTTP + JWT" --> filtros
  cliente -. "STOMP en /ws" .- avisos
  subgraph api [parqueaderos-api]
    filtros["Filtros<br/>id · límite · sesión · idempotencia"] --> controladores --> servicios --> repositorios
    servicios --> acceso[ControlAcceso]
    servicios -- "al confirmar" --> avisos[Avisos]
  end
  repositorios --> base[(PostgreSQL + PostGIS)]
  servicios -- "frame de la cámara" --> ocr["ocr/<br/>YOLO + PaddleOCR"]
```

Los paquetes de `com.usco.parqueaderos_api` van por funcionalidad; dentro, `controller` → `service` → `repository`.

| Paquete | Contiene |
|---|---|
| `auth` | registro, login, JWT, PIN, refresh y asignación de personal; `auth/acceso` decide quién puede qué |
| `user`, `vehicle` | usuarios, personas, roles, vehículos |
| `parking` | empresas, parqueaderos, su estructura y la búsqueda por cercanía; `parking/configuracion` lee y guarda el plano entero |
| `device`, `location` | dispositivos, país/departamento/ciudad |
| `ticket`, `placa` | entradas y salidas, recibo de ingreso; placas vetadas y exentas |
| `reservation`, `tariff` | reservas, tarifas y su cálculo |
| `billing`, `caja`, `subscription`, `convenio` | facturas, pagos, resoluciones, caja, suscripciones, convenios |
| `notification`, `ocr` | avisos por WebSocket y cliente del lector de placas |
| `catalog`, `config` | catálogos globales y por empresa, ajustes por empresa |
| `audit`, `report` | registro de auditoría y reportes |
| `idempotencia`, `common/web` | lo que se hace con cada petición antes de llegar al controlador |
| `documentacion` | lo que OpenAPI no puede deducir del código: sesión, cabeceras y errores |
| `common` | errores, respuesta `ApiResponse`, paginación, CORS y configuración transversal |

## Convenciones

- Los controladores solo traducen HTTP. Los servicios devuelven DTO mapeados dentro de la transacción: la conexión se
  suelta antes de escribir la respuesta (`open-in-view: false`).
- Un servicio nunca mira roles: pregunta a `ControlAcceso`, que corta con 403 (`exigir…`) o limita la consulta
  (`visibles…`). Un cambio de rol o de asignación vale desde la siguiente petición.
- Lo que sale de la base (avisos, correos, lectura de placas) espera a que la transacción se confirme (`@AlConfirmar`).
- La mayoría de las escrituras exigen la cabecera `X-Motivo-Operacion` (mínimo 10 caracteres; sin ella, 400
  `ERR_MOTIVO_OBLIGATORIO`); las excepciones están en `MotivoObligatorioInterceptor`.
- Los errores llevan `errorCode`; qué código es 409, 400 o 422 se decide solo en `GlobalExceptionHandler`.
- La descripción de cada ruta en OpenAPI es el javadoc de su método.

El build falla con avisos del compilador, con ficheros de más de 250 líneas o métodos de más de 60
([`checkstyle.xml`](../checkstyle.xml)) y, con base de datos, si baja la cobertura.

## Datos

```mermaid
erDiagram
  empresa ||--o{ parqueadero : tiene
  empresa ||--o{ usuario : emplea
  persona ||--o{ usuario : "entra con"
  persona |o--o{ vehiculo : posee
  usuario }o--o{ rol : usuario_rol
  usuario ||--o{ usuario_parqueadero : "trabaja en"
  parqueadero ||--o{ usuario_parqueadero : ""
  parqueadero ||--o{ nivel : ""
  nivel ||--o{ seccion : ""
  nivel ||--o{ camara : ""
  seccion ||--o{ sub_seccion : ""
  sub_seccion ||--o{ punto_parqueo : ""
  parqueadero ||--o{ tarifa : ""
  tarifa ||--o{ tarifa_franja : "cambia por hora"
  parqueadero ||--o{ placa_especial : "veta o exime"
  punto_parqueo ||--o{ ticket : ""
  vehiculo ||--o{ ticket : ""
  tarifa ||--o{ ticket : ""
  ticket |o--o{ factura : ""
  resolucion_dian |o--o{ factura : numera
  parqueadero ||--o{ resolucion_dian : ""
  factura ||--o{ pago : ""
  usuario ||--o{ caja : abre
  parqueadero ||--o{ caja : ""
  caja ||--o{ movimiento_caja : ""
  pago |o--o{ movimiento_caja : ""
  vehiculo ||--o{ suscripcion : ""
  tarifa ||--o{ suscripcion : ""
  suscripcion ||--o{ movimiento_saldo : ""
  suscripcion |o--o{ ticket : cubre
  convenio ||--o{ validacion_compra : ""
  ticket ||--o{ validacion_compra : ""
  usuario ||--o{ reserva : ""
  vehiculo ||--o{ reserva : ""
  punto_parqueo |o--o{ reserva : ""
```

Fuera del diagrama: catálogos (`estado`, `tipo_…`, `estado_…`), ubicaciones, dispositivos, reportes, `audit_log`,
`refresh_token` y `peticion_idempotente`.

- Vehículos y personas no son de ninguna empresa. Un `ADMIN` los ve todos, y solo cambia los vehículos que han pasado
  por su empresa (o por ninguna) y las personas sin cuenta en otra.
- El esquema lo cambian solo las migraciones de `src/main/resources/db/migration`. `V1` es el esquema de partida y no se
  ejecuta en una base que ya existía. `R__datos_base.sql` trae los datos de partida y se repite cuando cambia, así que no
  pisa lo que ya hay. Los tests arrancan con `ddl-auto=validate`: una entidad sin su migración no pasa.
- Una migración solo añade y no para el arranque por datos viejos. Una clave ajena se crea aunque haya filas que no
  cumplen: vale para lo nuevo y queda un aviso en el log. Las fechas al revés dejan sin su `CHECK` a esa tabla. Dos
  reservas ya solapadas dejan la regla solo para las que terminan después de migrar; si esas dos son futuras, no se crea.
- Un punto está en el plano si no están archivados ni él ni la subsección, la sección o el piso que lo contienen.
- La base impide por sí sola dos tickets en curso en el mismo punto o del mismo vehículo en un parqueadero, dos facturas
  vigentes de un ticket, dos reservas vivas del mismo punto que se crucen, dos cajas abiertas por persona y dos
  suscripciones activas del mismo tipo.
- Las columnas `…_por_usuario_id`, `audit_log` y `reporte_ejecutado` no tienen clave ajena: lo que hizo una persona sigue
  escrito aunque su cuenta desaparezca.
- Un ticket, una factura y un pago guardan copia de los nombres y de la tarifa de ese momento.
- Un pago cuenta el día en que se confirma por primera vez. Si deja de estar cobrado y se recupera, sigue en
  ese día cuando ya se había cerrado.
- Puede haber dos fichas de la misma placa escrita distinto (`ABC-123` y `ABC123`), de cuando no se normalizaba. Al entrar
  y al salir manda la que tiene el ticket en ese parqueadero, luego la que tiene suscripción en él.

## Lo que todavía no está conectado

- El enlace de pago es un simulacro (`STUB`): no hay pasarela integrada.
- No hay factura electrónica: la numeración usa la resolución registrada, pero nada se envía a la DIAN.
- Los ajustes y reglas de validación por empresa se guardan y se editan, pero los servicios no los aplican.
- El lector de placas solo reconoce las de carro (`ABC123`).
