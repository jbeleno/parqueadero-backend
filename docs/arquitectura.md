# Arquitectura

Jerarquía del dominio: Empresa → Parqueadero → Nivel → Sección → SubSección → Punto de parqueo.

Los paquetes de `com.usco.parqueaderos_api` van por funcionalidad; dentro, `controller` → `service` → `repository`.

| Paquete | Contiene |
|---|---|
| `auth` | registro, login, JWT, PIN, refresh, asignación de usuarios a parqueaderos |
| `user`, `vehicle` | usuarios, personas, roles, vehículos |
| `parking`, `device`, `location` | estructura del parqueadero, cámaras y dispositivos, país/departamento/ciudad |
| `ticket`, `reservation`, `tariff` | entradas y salidas, reservas, tarifas y cálculo |
| `billing`, `caja`, `subscription`, `convenio` | facturas, pagos, resoluciones, caja, suscripciones, convenios |
| `notification`, `ocr` | eventos por WebSocket y cliente del sidecar de placas |
| `catalog`, `config` | catálogos globales y por empresa, ajustes por empresa |
| `audit`, `report` | registro de auditoría y reportes |
| `common` | errores, respuesta `ApiResponse`, CORS y configuración transversal |

## Convenciones

- Los controladores devuelven DTO mapeados dentro de la transacción del servicio, nunca entidades con relaciones `LAZY`.
- La mayoría de las escrituras exigen la cabecera `X-Motivo-Operacion` (mínimo 10 caracteres; sin ella, 400 `ERR_MOTIVO_OBLIGATORIO`); las excepciones están en
  `MotivoObligatorioInterceptor`.
- `src/main/resources/data.sql` se ejecuta en cada arranque, así que tiene que ser idempotente. El lector de scripts
  de Spring no entiende bloques `DO $$ ... $$`.

## Lo que todavía no está conectado

- El enlace de pago es un simulacro (`STUB`): no hay pasarela integrada.
- Los ajustes y reglas de validación por empresa se guardan y se editan, pero la mayoría de los servicios no los consultan.
- Las columnas de geometría existen en PostGIS; no hay consultas espaciales.
