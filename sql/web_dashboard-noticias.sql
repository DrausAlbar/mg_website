-- Herramienta de noticias: columnas nuevas de web_dashboard (entidad WebDashboard).
-- En desarrollo las crea Hibernate (ddl-auto=update); en producción (validate) hay que ejecutar esto ANTES de
-- desplegar la nueva versión, o la web no arrancará. Se puede ejecutar varias veces sin problema.

ALTER TABLE web_dashboard
    ADD COLUMN IF NOT EXISTS summary    VARCHAR(300) NULL,
    ADD COLUMN IF NOT EXISTS pinned     BIT(1)       NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS expires_at DATETIME(6)  NULL,
    ADD COLUMN IF NOT EXISTS game       VARCHAR(30)  NOT NULL DEFAULT 'GENERAL';

-- Las categorías pasan a ser una lista fija (NewsCategory). Las filas antiguas con texto libre se siguen mostrando
-- tal cual, pero al editarlas hay que elegir una de la lista.
