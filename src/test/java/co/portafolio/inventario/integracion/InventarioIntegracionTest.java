package co.portafolio.inventario.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InventarioIntegracionTest extends IntegracionBase {

    @Test
    void entradaSumaStockYRecalculaCostoPromedio() throws Exception {
        long producto = productoConStock("Panela", "1800", "2500", 10, 4);
        String admin = tokenAdmin();
        long proveedor = leer(enviar(post("/api/proveedores"), admin, Map.of("nombre", "Trapiche"))).get("id").asLong();

        enviar(post("/api/entradas"), admin, Map.of("proveedorId", proveedor, "items", new Object[] {
            Map.of("productoId", producto, "cantidad", 10, "costoUnitario", 2200)}))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].cantidad").value(10));

        assertThat(stockEnBd(producto)).isEqualTo(20);
        BigDecimal costo = jdbc.queryForObject("SELECT precio_compra FROM producto WHERE id = ?", BigDecimal.class, producto);
        assertThat(costo).isEqualByComparingTo("2000");
    }

    @Test
    void alertasDeStockBajoPorVencerYVencidos() throws Exception {
        String admin = tokenAdmin();
        long bajo = productoConStock("Stock bajo", "1000", "1500", 3, 3);
        long porVencer = productoConStock("Yogur", "1900", "2700", 10, 2);
        long vencido = productoConStock("Queso", "5200", "7000", 4, 1);
        long lejano = productoConStock("Atún", "4000", "5500", 10, 2);
        jdbc.update("UPDATE producto SET fecha_vencimiento = '2026-11-25' WHERE id = ?", porVencer);
        jdbc.update("UPDATE producto SET fecha_vencimiento = '2026-11-18' WHERE id = ?", vencido);
        jdbc.update("UPDATE producto SET fecha_vencimiento = '2027-06-01' WHERE id = ?", lejano);

        enviar(get("/api/alertas"), admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockBajo[*].id", hasItem((int) bajo)))
                .andExpect(jsonPath("$.stockBajo[*].id", not(hasItem((int) porVencer))))
                .andExpect(jsonPath("$.porVencer[*].id", hasItem((int) porVencer)))
                .andExpect(jsonPath("$.porVencer[*].id", not(hasItem((int) lejano))))
                .andExpect(jsonPath("$.vencidos[*].id", hasItem((int) vencido)))
                .andExpect(jsonPath("$.porVencer[?(@.id == " + porVencer + ")].diasParaVencer").value(6));
    }

    @Test
    void productoDuplicadoYValidaciones() throws Exception {
        String admin = tokenAdmin();
        long producto = productoConStock("Único", "100", "200", 0, 0);
        String codigo = leer(enviar(get("/api/productos/" + producto), admin, null)).get("codigoBarras").asText();
        long categoria = leer(enviar(get("/api/productos/" + producto), admin, null)).get("categoriaId").asLong();

        enviar(post("/api/productos"), admin, Map.of("codigoBarras", codigo, "nombre", "Copia", "categoriaId", categoria,
                "precioCompra", 100, "precioVenta", 200, "stockMinimo", 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CODIGO_DUPLICADO"));
        enviar(post("/api/productos"), admin, Map.of("codigoBarras", "x", "nombre", "", "categoriaId", categoria,
                "precioCompra", -1, "precioVenta", 200, "stockMinimo", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigoBarras").exists())
                .andExpect(jsonPath("$.campos.precioCompra").exists());
        enviar(put("/api/productos/" + producto), admin, Map.of("codigoBarras", codigo, "nombre", "Renombrado",
                "categoriaId", categoria, "precioCompra", 100, "precioVenta", 250, "stockMinimo", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.margenPorcentaje").value(60.0));
    }

    @Test
    void entradaVencidaSeRechazaSinTocarStock() throws Exception {
        long producto = productoConStock("Jugo", "1700", "2600", 5, 2);
        String admin = tokenAdmin();
        long proveedor = leer(enviar(post("/api/proveedores"), admin, Map.of("nombre", "Jugos SA"))).get("id").asLong();
        enviar(post("/api/entradas"), admin, Map.of("proveedorId", proveedor, "items", new Object[] {
            Map.of("productoId", producto, "cantidad", 5, "costoUnitario", 1700, "fechaVencimiento", "2026-11-01")}))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("ENTRADA_VENCIDA"));
        assertThat(stockEnBd(producto)).isEqualTo(5);
    }

    @Test
    void swaggerYHealth() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
