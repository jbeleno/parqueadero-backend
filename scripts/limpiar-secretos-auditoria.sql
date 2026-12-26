-- Quita hashes, PIN y tokens de las filas de audit_log ya guardadas. Sacar copia de la tabla antes.
BEGIN;

CREATE FUNCTION pg_temp.sin_secretos(j jsonb) RETURNS jsonb LANGUAGE plpgsql AS $$
BEGIN
    IF jsonb_typeof(j) = 'object' THEN
        RETURN COALESCE((SELECT jsonb_object_agg(key, pg_temp.sin_secretos(value)) FROM jsonb_each(j)
            WHERE key NOT IN ('password', 'passwordHash', 'pinCodigo', 'pinExpiracion', 'token',
                              'accessToken', 'refreshToken', 'passwordAccesoCifrado')), '{}'::jsonb);
    ELSIF jsonb_typeof(j) = 'array' THEN
        RETURN COALESCE((SELECT jsonb_agg(pg_temp.sin_secretos(value) ORDER BY orden)
            FROM jsonb_array_elements(j) WITH ORDINALITY AS t(value, orden)), '[]'::jsonb);
    END IF;
    RETURN j;
END $$;

UPDATE audit_log
   SET valores_antes = pg_temp.sin_secretos(valores_antes),
       valores_despues = pg_temp.sin_secretos(valores_despues)
 WHERE concat(valores_antes::text, valores_despues::text)
       ~ '"(password|passwordHash|pinCodigo|pinExpiracion|token|accessToken|refreshToken|passwordAccesoCifrado)":';

COMMIT;
