CREATE TABLE usuario (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

CREATE TABLE categoria (
    id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    CONSTRAINT uk_categoria_nombre UNIQUE (nombre)
);

CREATE TABLE proveedor (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre   VARCHAR(120) NOT NULL,
    nit      VARCHAR(20),
    telefono VARCHAR(30),
    email    VARCHAR(120),
    activo   BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE producto (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_barras     VARCHAR(40)    NOT NULL,
    nombre            VARCHAR(150)   NOT NULL,
    categoria_id      BIGINT         NOT NULL,
    precio_compra     DECIMAL(12, 2) NOT NULL,
    precio_venta      DECIMAL(12, 2) NOT NULL,
    stock             INT            NOT NULL DEFAULT 0,
    stock_minimo      INT            NOT NULL DEFAULT 0,
    fecha_vencimiento DATE,
    activo            BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_producto_codigo UNIQUE (codigo_barras),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT ck_producto_stock CHECK (stock >= 0),
    CONSTRAINT ck_producto_precios CHECK (precio_compra >= 0 AND precio_venta >= 0)
);

CREATE INDEX idx_producto_vencimiento ON producto (fecha_vencimiento);

CREATE TABLE entrada_inventario (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id       BIGINT         NOT NULL,
    proveedor_id      BIGINT         NOT NULL,
    usuario_id        BIGINT         NOT NULL,
    cantidad          INT            NOT NULL,
    costo_unitario    DECIMAL(12, 2) NOT NULL,
    fecha_vencimiento DATE,
    fecha             DATETIME(6)    NOT NULL,
    observacion       VARCHAR(200),
    CONSTRAINT fk_entrada_producto FOREIGN KEY (producto_id) REFERENCES producto (id),
    CONSTRAINT fk_entrada_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedor (id),
    CONSTRAINT fk_entrada_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_entrada_cantidad CHECK (cantidad > 0)
);

CREATE INDEX idx_entrada_fecha ON entrada_inventario (fecha);

CREATE TABLE caja (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    cajero_id      BIGINT         NOT NULL,
    estado         VARCHAR(10)    NOT NULL,
    abierta_en     DATETIME(6)    NOT NULL,
    monto_inicial  DECIMAL(12, 2) NOT NULL,
    cerrada_en     DATETIME(6),
    cerrada_por_id BIGINT,
    monto_esperado DECIMAL(12, 2),
    monto_contado  DECIMAL(12, 2),
    diferencia     DECIMAL(12, 2),
    CONSTRAINT fk_caja_cajero FOREIGN KEY (cajero_id) REFERENCES usuario (id),
    CONSTRAINT fk_caja_cerrada_por FOREIGN KEY (cerrada_por_id) REFERENCES usuario (id)
);

CREATE INDEX idx_caja_cajero_estado ON caja (cajero_id, estado);

CREATE TABLE venta (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    caja_id          BIGINT         NOT NULL,
    cajero_id        BIGINT         NOT NULL,
    fecha            DATETIME(6)    NOT NULL,
    metodo_pago      VARCHAR(15)    NOT NULL,
    total            DECIMAL(12, 2) NOT NULL,
    costo_total      DECIMAL(12, 2) NOT NULL,
    monto_recibido   DECIMAL(12, 2),
    cambio           DECIMAL(12, 2),
    estado           VARCHAR(12)    NOT NULL,
    motivo_anulacion VARCHAR(200),
    anulada_en       DATETIME(6),
    anulada_por_id   BIGINT,
    CONSTRAINT fk_venta_caja FOREIGN KEY (caja_id) REFERENCES caja (id),
    CONSTRAINT fk_venta_cajero FOREIGN KEY (cajero_id) REFERENCES usuario (id),
    CONSTRAINT fk_venta_anulada_por FOREIGN KEY (anulada_por_id) REFERENCES usuario (id)
);

CREATE INDEX idx_venta_fecha_estado ON venta (fecha, estado);
CREATE INDEX idx_venta_caja ON venta (caja_id);

CREATE TABLE detalle_venta (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    venta_id        BIGINT         NOT NULL,
    producto_id     BIGINT         NOT NULL,
    cantidad        INT            NOT NULL,
    precio_unitario DECIMAL(12, 2) NOT NULL,
    costo_unitario  DECIMAL(12, 2) NOT NULL,
    subtotal        DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_detalle_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_id) REFERENCES producto (id),
    CONSTRAINT ck_detalle_cantidad CHECK (cantidad > 0)
);

CREATE INDEX idx_detalle_producto ON detalle_venta (producto_id);
