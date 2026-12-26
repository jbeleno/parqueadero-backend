-- Lo que se respondió a cada petición con Idempotency-Key, para no repetirla. Sin estado_http: en curso o cortada a medias.
CREATE TABLE peticion_idempotente (
    usuario_id  bigint       NOT NULL,
    clave       varchar(255) NOT NULL,
    huella      varchar(64)  NOT NULL,
    estado_http smallint,
    tipo        varchar(100),
    respuesta   bytea,
    creada_en   timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_peticion_idempotente PRIMARY KEY (usuario_id, clave),
    CONSTRAINT fk_peticion_idempotente_usuario_id FOREIGN KEY (usuario_id) REFERENCES usuario ON DELETE CASCADE
);
CREATE INDEX ix_peticion_idempotente_creada ON peticion_idempotente (creada_en);
