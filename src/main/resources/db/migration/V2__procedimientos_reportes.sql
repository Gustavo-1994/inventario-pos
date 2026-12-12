DELIMITER $$

CREATE PROCEDURE sp_ventas_por_dia(IN p_desde DATE, IN p_hasta DATE)
READS SQL DATA
BEGIN
    SELECT DATE(v.fecha)                          AS dia,
           COUNT(*)                               AS numero_ventas,
           SUM(v.total)                           AS total,
           SUM(v.costo_total)                     AS costo,
           SUM(v.total - v.costo_total)           AS ganancia
    FROM venta v
    WHERE v.estado = 'COMPLETADA'
      AND v.fecha >= p_desde
      AND v.fecha < DATE_ADD(p_hasta, INTERVAL 1 DAY)
    GROUP BY DATE(v.fecha)
    ORDER BY dia;
END$$

CREATE PROCEDURE sp_ventas_por_mes(IN p_anio INT)
READS SQL DATA
BEGIN
    SELECT MONTH(v.fecha)                         AS mes,
           COUNT(*)                               AS numero_ventas,
           SUM(v.total)                           AS total,
           SUM(v.costo_total)                     AS costo,
           SUM(v.total - v.costo_total)           AS ganancia
    FROM venta v
    WHERE v.estado = 'COMPLETADA'
      AND v.fecha >= MAKEDATE(p_anio, 1)
      AND v.fecha < MAKEDATE(p_anio + 1, 1)
    GROUP BY MONTH(v.fecha)
    ORDER BY mes;
END$$

CREATE PROCEDURE sp_productos_mas_vendidos(IN p_desde DATE, IN p_hasta DATE, IN p_limite INT)
READS SQL DATA
BEGIN
    SELECT p.id                                           AS producto_id,
           p.codigo_barras                                AS codigo_barras,
           p.nombre                                       AS nombre,
           SUM(d.cantidad)                                AS unidades,
           SUM(d.subtotal)                                AS ingresos,
           SUM(d.subtotal - d.costo_unitario * d.cantidad) AS ganancia
    FROM detalle_venta d
    JOIN venta v    ON v.id = d.venta_id
    JOIN producto p ON p.id = d.producto_id
    WHERE v.estado = 'COMPLETADA'
      AND v.fecha >= p_desde
      AND v.fecha < DATE_ADD(p_hasta, INTERVAL 1 DAY)
    GROUP BY p.id, p.codigo_barras, p.nombre
    ORDER BY unidades DESC, ingresos DESC, p.nombre
    LIMIT p_limite;
END$$

CREATE PROCEDURE sp_productos_menos_vendidos(IN p_desde DATE, IN p_hasta DATE, IN p_limite INT)
READS SQL DATA
BEGIN
    SELECT p.id                     AS producto_id,
           p.codigo_barras          AS codigo_barras,
           p.nombre                 AS nombre,
           COALESCE(s.unidades, 0)  AS unidades,
           COALESCE(s.ingresos, 0)  AS ingresos,
           COALESCE(s.ganancia, 0)  AS ganancia
    FROM producto p
    LEFT JOIN (
        SELECT d.producto_id,
               SUM(d.cantidad)                                 AS unidades,
               SUM(d.subtotal)                                 AS ingresos,
               SUM(d.subtotal - d.costo_unitario * d.cantidad) AS ganancia
        FROM detalle_venta d
        JOIN venta v ON v.id = d.venta_id
        WHERE v.estado = 'COMPLETADA'
          AND v.fecha >= p_desde
          AND v.fecha < DATE_ADD(p_hasta, INTERVAL 1 DAY)
        GROUP BY d.producto_id
    ) s ON s.producto_id = p.id
    WHERE p.activo = TRUE
    ORDER BY unidades ASC, p.nombre
    LIMIT p_limite;
END$$

CREATE PROCEDURE sp_margen_por_categoria(IN p_desde DATE, IN p_hasta DATE)
READS SQL DATA
BEGIN
    SELECT c.nombre                                         AS categoria,
           SUM(d.subtotal)                                  AS ingresos,
           SUM(d.costo_unitario * d.cantidad)               AS costo,
           SUM(d.subtotal - d.costo_unitario * d.cantidad)  AS ganancia,
           ROUND(SUM(d.subtotal - d.costo_unitario * d.cantidad) * 100
                 / NULLIF(SUM(d.subtotal), 0), 1)           AS margen_pct
    FROM detalle_venta d
    JOIN venta v     ON v.id = d.venta_id
    JOIN producto p  ON p.id = d.producto_id
    JOIN categoria c ON c.id = p.categoria_id
    WHERE v.estado = 'COMPLETADA'
      AND v.fecha >= p_desde
      AND v.fecha < DATE_ADD(p_hasta, INTERVAL 1 DAY)
    GROUP BY c.id, c.nombre
    ORDER BY ganancia DESC, c.nombre;
END$$

CREATE PROCEDURE sp_resumen_ventas(IN p_desde DATE, IN p_hasta DATE)
READS SQL DATA
BEGIN
    SELECT COUNT(CASE WHEN v.estado = 'COMPLETADA' THEN 1 END)                          AS numero_ventas,
           COALESCE(SUM(CASE WHEN v.estado = 'COMPLETADA' THEN v.total END), 0)         AS total,
           COALESCE(SUM(CASE WHEN v.estado = 'COMPLETADA' THEN v.costo_total END), 0)   AS costo,
           COALESCE(SUM(CASE WHEN v.estado = 'COMPLETADA' THEN v.total - v.costo_total END), 0) AS ganancia,
           COALESCE(ROUND(AVG(CASE WHEN v.estado = 'COMPLETADA' THEN v.total END), 2), 0) AS ticket_promedio,
           COUNT(CASE WHEN v.estado = 'ANULADA' THEN 1 END)                             AS anuladas
    FROM venta v
    WHERE v.fecha >= p_desde
      AND v.fecha < DATE_ADD(p_hasta, INTERVAL 1 DAY);
END$$

DELIMITER ;
