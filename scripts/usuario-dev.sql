\set ON_ERROR_STOP on
CREATE EXTENSION IF NOT EXISTS pgcrypto;

WITH nueva_persona AS (
    INSERT INTO persona (nombre, apellido, fecha_creacion)
    SELECT 'Usuario', 'Local', now()
    WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE correo = :'correo')
    RETURNING id
), nuevo_usuario AS (
    INSERT INTO usuario (correo, password_hash, confirmado, intentos_fallidos, empresa_id, estado_id, persona_id, fecha_creacion)
    SELECT :'correo', crypt(:'password', gen_salt('bf', 10)), true, 0, 1, 1, id, now()
    FROM nueva_persona
    RETURNING id
)
INSERT INTO usuario_rol (usuario_id, rol_id, fecha_creacion)
SELECT u.id, r.id, now()
FROM nuevo_usuario u
JOIN rol r ON r.nombre = :'rol';

SELECT u.correo, r.nombre AS rol
FROM usuario u
JOIN usuario_rol ur ON ur.usuario_id = u.id
JOIN rol r ON r.id = ur.rol_id
WHERE u.correo = :'correo';
