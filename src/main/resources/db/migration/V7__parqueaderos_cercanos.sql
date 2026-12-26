-- La búsqueda por cercanía usa esta misma expresión: sin ella el índice no sirve.
CREATE INDEX ix_parqueadero_ubicacion ON parqueadero
    USING gist ((ST_SetSRID(ST_MakePoint(longitud, latitud), 4326)::geography));
