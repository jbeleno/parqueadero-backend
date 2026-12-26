ALTER TABLE parqueadero
    ADD COLUMN poliza_numero varchar(100),
    ADD COLUMN poliza_aseguradora varchar(200),
    ADD COLUMN reclamaciones text;
ALTER TABLE ticket ADD COLUMN bienes_declarados varchar(500);
