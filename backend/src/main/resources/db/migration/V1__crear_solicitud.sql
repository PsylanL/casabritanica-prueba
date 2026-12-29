CREATE TABLE solicitud (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cliente_documento  text        NOT NULL,
    cliente_nombre     text        NOT NULL,
    factura_numero     text        NOT NULL,
    factura_clave      text        NOT NULL,
    factura_fecha      date        NOT NULL,
    pieza_referencia   text        NOT NULL,
    pieza_clave        text        NOT NULL,
    pieza_tipo         text        NOT NULL CHECK (pieza_tipo IN ('BATERIA', 'OTRA')),
    valor              bigint      NOT NULL CHECK (valor > 0),
    descripcion_falla  text        NOT NULL,
    -- Se guardan los valores aplicados: si la política cambia, los casos viejos no se alteran.
    meses_garantia     int         NOT NULL,
    garantia_vence     date        NOT NULL,
    aprobador          text        NOT NULL CHECK (aprobador IN ('JEFE_REPUESTOS', 'GERENCIA')),
    estado             text        NOT NULL DEFAULT 'PENDIENTE',
    decidido_por       text,
    decidido_en        timestamptz,
    motivo_rechazo     text,
    creado_en          timestamptz NOT NULL,

    CONSTRAINT solicitud_pieza_por_factura UNIQUE (factura_clave, pieza_clave),
    CONSTRAINT solicitud_decision_completa CHECK (
        (estado = 'PENDIENTE' AND decidido_por IS NULL AND decidido_en IS NULL AND motivo_rechazo IS NULL)
        OR (estado = 'APROBADA' AND decidido_por IS NOT NULL AND decidido_en IS NOT NULL AND motivo_rechazo IS NULL)
        OR (estado = 'RECHAZADA' AND decidido_por IS NOT NULL AND decidido_en IS NOT NULL AND motivo_rechazo IS NOT NULL)
    )
);
