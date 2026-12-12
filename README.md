# Inventario y punto de venta

Punto de venta con control de inventario para tiendas de barrio, papelerías y ferreterías. Se usa desde un computador o una tablet, con lector de código de barras USB o con la cámara.

## Qué hace

**Cajero**
- Abre su caja, vende escaneando o buscando por nombre y cobra en efectivo (con cálculo del cambio), tarjeta o transferencia.
- Cierra la caja y ve la diferencia entre lo esperado y lo contado.
- Puede anular sus ventas mientras su caja siga abierta.

**Administrador**
- Gestiona productos, categorías, proveedores y entradas de mercancía.
- Ve las alertas de stock bajo, de productos por vencer y de vencidos.
- Consulta los reportes de ventas por día y por mes, los productos más y menos vendidos y el margen por categoría.
- Revisa el historial de cajas y gestiona los usuarios.

## Reglas

- No se venden más unidades de las que hay. Esto se valida en la aplicación y también con un `CHECK` en la tabla.
- Cada venta descuenta el stock en una sola transacción: si falla un producto, no se descuenta nada.
- Al vender se bloquean las filas de los productos en orden de id. Si dos cajeros venden la última unidad al mismo tiempo, solo uno lo logra.
- Una venta anulada devuelve las unidades y guarda el motivo.
- La caja solo la cierra quien la abrió o un administrador.
- El efectivo esperado es la base inicial más las ventas en efectivo no anuladas.
- No se venden productos vencidos.
- Cada entrada de mercancía recalcula el costo con promedio ponderado.

Los reportes salen de procedimientos almacenados en MySQL (`V2__procedimientos_reportes.sql`).

```mermaid
flowchart LR
    T[Tablet / PC] -->|JWT| API[Spring Boot]
    API -->|JPA| DB[(MySQL)]
    API -->|CALL sp_*| DB
```

## Stack

Java 21, Spring Boot 3.5, MySQL 8 con Flyway y procedimientos almacenados, JWT y Swagger. El frontend es HTML, CSS y JavaScript, con ZXing para leer códigos con la cámara. Las pruebas usan JUnit 5, Mockito, MockMvc y Testcontainers.

## Cómo correrlo

```bash
cp .env.example .env
docker compose up --build
```

App en http://localhost:8080 y Swagger en http://localhost:8080/swagger-ui.html.

Con `APP_DEMO=true` se cargan productos y 30 días de ventas de ejemplo. Usuarios:

| Usuario | Contraseña | Rol |
|---|---|---|
| admin@tienda.co | Admin1234 | Administrador |
| cajero@tienda.co | Cajero123 | Cajero |

La cámara del navegador solo funciona en `https` o en `localhost`. El lector USB funciona como un teclado: con el cursor en el campo de código, cada lectura agrega el producto al carrito.

## Pruebas

```bash
mvn verify
```

Las pruebas de integración necesitan Docker porque levantan un MySQL real con Testcontainers. Sin Docker se omiten y las unitarias corren igual.

- `CalculosVentaTest`, `ReglasInventarioTest`: totales, márgenes, cambio, alertas, costo promedio y cuadre.
- `VentaServiceTest`, `CajaServiceTest`: reglas de venta, anulación y caja, con Mockito.
- `VentaIntegracionTest`: venta completa verificando el stock en la base, rollback, anulación, cierre de caja y dos ventas simultáneas de la última unidad.
- `ProcedimientosIntegracionTest`: cada procedimiento con datos conocidos (`src/test/resources/sql/datos_reportes.sql`).
- `InventarioIntegracionTest`: entradas, alertas y validaciones.

## Respaldo

```bash
./scripts/respaldo.sh
./scripts/restaurar.sh respaldos/<archivo>.sql.gz
```

El detalle está en [docs/RESPALDO.md](docs/RESPALDO.md).

## Pendiente

- Sugerencia de pedido según el ritmo de ventas.
- Exportar reportes a Excel o PDF.
- Facturación electrónica (no está incluida).
