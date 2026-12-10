-- =====================================================================
-- ESQUEMA BD v1 · App de ingresos y gastos (TFG DAM)
-- PostgreSQL 18
-- Ejecutar conectado como d_bosch a la base finanzas_db (Query Tool, F5).
-- Todo va dentro de una transacción: si algo falla, no queda nada a medias.
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------------
-- USUARIOS
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          varchar(255) NOT NULL,
    password_hash  varchar(255) NOT NULL,
    nombre         varchar(100) NOT NULL,
    creado_en      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_usuarios_email CHECK (position('@' in email) > 1)
);

-- Email único sin distinguir mayúsculas: "Ana@x.com" y "ana@x.com" son el mismo.
CREATE UNIQUE INDEX ux_usuarios_email ON usuarios (lower(email));

-- ---------------------------------------------------------------------
-- CUENTAS (carteras: efectivo, banco, tarjeta...)
-- ---------------------------------------------------------------------
CREATE TABLE cuentas (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id     bigint        NOT NULL,
    nombre         varchar(60)   NOT NULL,
    saldo_inicial  numeric(12,2) NOT NULL DEFAULT 0,   -- puede ser negativo (deuda)
    creado_en      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_cuentas_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT uq_cuentas_usuario_nombre UNIQUE (usuario_id, nombre),
    CONSTRAINT ck_cuentas_nombre CHECK (length(btrim(nombre)) > 0)
);

-- ---------------------------------------------------------------------
-- CATEGORIAS (propias de cada usuario; el tipo vive aquí)
-- ---------------------------------------------------------------------
CREATE TABLE categorias (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id  bigint      NOT NULL,
    nombre      varchar(60) NOT NULL,
    tipo        varchar(7)  NOT NULL,
    creado_en   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_categorias_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_categorias_tipo   CHECK (tipo IN ('INGRESO', 'GASTO')),
    CONSTRAINT ck_categorias_nombre CHECK (length(btrim(nombre)) > 0),
    -- Permite "Otros" como ingreso y como gasto, pero no duplicados exactos.
    CONSTRAINT uq_categorias_usuario_nombre_tipo UNIQUE (usuario_id, nombre, tipo)
);

-- ---------------------------------------------------------------------
-- TRANSACCIONES (cada ingreso o gasto)
-- ---------------------------------------------------------------------
CREATE TABLE transacciones (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cuenta_id     bigint        NOT NULL,
    categoria_id  bigint        NOT NULL,
    importe       numeric(12,2) NOT NULL,   -- siempre positivo; el signo lo da el tipo de la categoría
    fecha         date          NOT NULL,   -- día elegido por el usuario (sin hora)
    descripcion   varchar(255),             -- opcional
    creado_en     timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_transacciones_cuenta
        FOREIGN KEY (cuenta_id) REFERENCES cuentas (id) ON DELETE CASCADE,
    CONSTRAINT fk_transacciones_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id) ON DELETE RESTRICT,
    CONSTRAINT ck_transacciones_importe CHECK (importe > 0)
);

-- Listados y balances por cuenta y rango de fechas (el uso más frecuente).
CREATE INDEX ix_transacciones_cuenta_fecha ON transacciones (cuenta_id, fecha DESC);

-- Gasto por categoría, y comprobación rápida al intentar borrar una categoría.
CREATE INDEX ix_transacciones_categoria ON transacciones (categoria_id);

-- ---------------------------------------------------------------------
-- COMENTARIOS (documentación dentro de la propia BD)
-- ---------------------------------------------------------------------
COMMENT ON TABLE  usuarios      IS 'Usuarios registrados de la app (el modo invitado no se guarda aquí).';
COMMENT ON TABLE  cuentas       IS 'Carteras de un usuario. Saldo actual = saldo_inicial + ingresos - gastos.';
COMMENT ON TABLE  categorias    IS 'Categorías propias de cada usuario, de tipo INGRESO o GASTO.';
COMMENT ON TABLE  transacciones IS 'Ingresos y gastos. El tipo se obtiene de la categoría.';
COMMENT ON COLUMN usuarios.password_hash   IS 'Hash de la contraseña; nunca la contraseña en claro.';
COMMENT ON COLUMN transacciones.importe    IS 'Euros con 2 decimales, siempre > 0.';

COMMIT;
