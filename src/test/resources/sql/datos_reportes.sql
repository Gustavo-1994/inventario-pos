INSERT INTO usuario (id, nombre, email, password_hash, rol, activo)
VALUES (900, 'Cajero Reportes', 'reportes@test.co', '$2a$10$abcdefghijklmnopqrstuuJ1Zl1m2Q0cJm2s3QZs5W7Yq6Wm4dS6e', 'CAJERO', TRUE);

INSERT INTO categoria (id, nombre) VALUES (900, 'Bebidas R'), (901, 'Aseo R');

INSERT INTO producto (id, codigo_barras, nombre, categoria_id, precio_compra, precio_venta, stock, stock_minimo, activo) VALUES
    (900, 'R-A', 'Agua 600 ml',       900, 1000.00, 1500.00, 50, 5, TRUE),
    (901, 'R-B', 'Bebida energética', 900, 2000.00, 3000.00, 50, 5, TRUE),
    (902, 'R-C', 'Cloro 1 L',         901,  500.00, 1000.00, 50, 5, TRUE),
    (903, 'R-D', 'Detergente 500 g',  901, 3000.00, 4500.00, 50, 5, TRUE);

INSERT INTO caja (id, cajero_id, estado, abierta_en, monto_inicial)
VALUES (900, 900, 'CERRADA', '2026-09-30 07:00:00', 0.00);

INSERT INTO venta (id, caja_id, cajero_id, fecha, metodo_pago, total, costo_total, estado) VALUES
    (900, 900, 900, '2026-10-05 10:00:00', 'EFECTIVO',  4000.00, 2500.00, 'COMPLETADA'),
    (901, 900, 900, '2026-10-05 15:00:00', 'TARJETA',   3000.00, 2000.00, 'COMPLETADA'),
    (902, 900, 900, '2026-10-06 09:00:00', 'EFECTIVO',  6000.00, 4000.00, 'COMPLETADA'),
    (903, 900, 900, '2026-10-06 11:00:00', 'EFECTIVO', 15000.00, 10000.00, 'ANULADA'),
    (904, 900, 900, '2026-11-02 10:00:00', 'EFECTIVO',  3000.00, 1500.00, 'COMPLETADA'),
    (905, 900, 900, '2026-09-30 23:59:59', 'EFECTIVO',  1500.00, 1000.00, 'COMPLETADA');

INSERT INTO detalle_venta (venta_id, producto_id, cantidad, precio_unitario, costo_unitario, subtotal) VALUES
    (900, 900, 2, 1500.00, 1000.00, 3000.00),
    (900, 902, 1, 1000.00,  500.00, 1000.00),
    (901, 901, 1, 3000.00, 2000.00, 3000.00),
    (902, 900, 4, 1500.00, 1000.00, 6000.00),
    (903, 901, 5, 3000.00, 2000.00, 15000.00),
    (904, 902, 3, 1000.00,  500.00, 3000.00),
    (905, 900, 1, 1500.00, 1000.00, 1500.00);
