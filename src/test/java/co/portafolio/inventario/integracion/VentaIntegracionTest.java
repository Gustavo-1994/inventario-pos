package co.portafolio.inventario.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.portafolio.inventario.domain.MetodoPago;
import co.portafolio.inventario.domain.Rol;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.UsuarioRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.service.CajaService;
import co.portafolio.inventario.service.VentaService;
import co.portafolio.inventario.web.dto.VentaDtos.ItemVentaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.VentaRequest;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class VentaIntegracionTest extends IntegracionBase {

    @Autowired VentaService ventas;
    @Autowired CajaService cajas;
    @Autowired UsuarioRepository usuarios;

    private Map<String, Object> venta(MetodoPago metodo, Integer recibido, Object... items) {
        return recibido == null
                ? Map.of("metodoPago", metodo, "items", items)
                : Map.of("metodoPago", metodo, "montoRecibido", recibido, "items", items);
    }

    @Test
    void ventaCompletaDescuentaStockEnLaBaseDeDatos() throws Exception {
        long arroz = productoConStock("Arroz 500 g", "2100", "2800", 10, 3);
        long aceite = productoConStock("Aceite 1 L", "8200", "10500", 5, 2);
        String cajero = cajeroConCajaAbierta();

        JsonNode v = leer(enviar(post("/api/ventas"), cajero, venta(MetodoPago.EFECTIVO, 20000,
                Map.of("productoId", arroz, "cantidad", 2), Map.of("productoId", aceite, "cantidad", 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(16100.0))
                .andExpect(jsonPath("$.cambio").value(3900.0))
                .andExpect(jsonPath("$.detalles.length()").value(2)));

        assertThat(stockEnBd(arroz)).isEqualTo(8);
        assertThat(stockEnBd(aceite)).isEqualTo(4);
        Integer detalles = jdbc.queryForObject("SELECT COUNT(*) FROM detalle_venta WHERE venta_id = ?",
                Integer.class, v.get("id").asLong());
        assertThat(detalles).isEqualTo(2);
    }

    @Test
    void siUnItemNoTieneStockNoSeDescuentaNinguno() throws Exception {
        long conStock = productoConStock("Jabón", "1900", "2600", 10, 2);
        long sinStock = productoConStock("Cloro", "3000", "4200", 1, 2);
        String cajero = cajeroConCajaAbierta();
        Integer ventasAntes = jdbc.queryForObject("SELECT COUNT(*) FROM venta", Integer.class);

        enviar(post("/api/ventas"), cajero, venta(MetodoPago.TARJETA, null,
                Map.of("productoId", conStock, "cantidad", 3), Map.of("productoId", sinStock, "cantidad", 2)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("STOCK_INSUFICIENTE"));

        assertThat(stockEnBd(conStock)).isEqualTo(10);
        assertThat(stockEnBd(sinStock)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM venta", Integer.class)).isEqualTo(ventasAntes);
    }

    @Test
    void anulacionDevuelveUnidadesYNoCuentaEnCaja() throws Exception {
        long producto = productoConStock("Café 250 g", "7300", "9200", 6, 2);
        String cajero = cajeroConCajaAbierta();
        long ventaId = leer(enviar(post("/api/ventas"), cajero, venta(MetodoPago.EFECTIVO, null,
                Map.of("productoId", producto, "cantidad", 4))).andExpect(status().isCreated())).get("id").asLong();
        assertThat(stockEnBd(producto)).isEqualTo(2);

        enviar(post("/api/ventas/" + ventaId + "/anular"), cajero, Map.of("motivo", "abc"))
                .andExpect(status().isBadRequest());
        enviar(post("/api/ventas/" + ventaId + "/anular"), cajero, Map.of("motivo", "Cliente desistió"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.motivoAnulacion").value("Cliente desistió"));
        assertThat(stockEnBd(producto)).isEqualTo(6);

        enviar(get("/api/cajas/actual"), cajero, null)
                .andExpect(jsonPath("$.efectivoEsperado").value(50000.0))
                .andExpect(jsonPath("$.anuladas").value(1));
    }

    @Test
    void cierreDeCajaCalculaDiferenciaYSoloLoHaceQuienLaAbrio() throws Exception {
        long producto = productoConStock("Galletas", "1000", "1600", 20, 5);
        String cajero = cajeroConCajaAbierta();
        String otro = cajeroConCajaAbierta();
        enviar(post("/api/ventas"), cajero, venta(MetodoPago.EFECTIVO, 10000,
                Map.of("productoId", producto, "cantidad", 5))).andExpect(status().isCreated());
        enviar(post("/api/ventas"), cajero, venta(MetodoPago.TARJETA, null,
                Map.of("productoId", producto, "cantidad", 2))).andExpect(status().isCreated());

        JsonNode resumen = leer(enviar(get("/api/cajas/actual"), cajero, null)
                .andExpect(jsonPath("$.efectivoEsperado").value(58000.0))
                .andExpect(jsonPath("$.totalPorMetodo.TARJETA").value(3200.0)));
        long cajaId = resumen.get("caja").get("id").asLong();

        enviar(post("/api/cajas/" + cajaId + "/cerrar"), otro, Map.of("montoContado", 58000))
                .andExpect(status().isForbidden());
        enviar(post("/api/cajas/" + cajaId + "/cerrar"), cajero, Map.of("montoContado", 57500))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.montoEsperado").value(58000.0))
                .andExpect(jsonPath("$.diferencia").value(-500.0));

        enviar(post("/api/ventas"), cajero, venta(MetodoPago.TARJETA, null, Map.of("productoId", producto, "cantidad", 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("SIN_CAJA_ABIERTA"));
    }

    @Test
    void dosVentasSimultaneasDelUltimoProductoSoloUnaGana() throws Exception {
        long producto = productoConStock("Última unidad", "1000", "2000", 1, 0);
        List<UsuarioAutenticado> actores = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            cajeroConCajaAbierta();
            var u = usuarios.findByEmailIgnoreCase("cajero" + secuenciaActual() + "@test.co").orElseThrow();
            actores.add(new UsuarioAutenticado(u.getId(), u.getEmail(), Rol.CAJERO));
        }
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (UsuarioAutenticado actor : actores) {
            Callable<Boolean> tarea = () -> {
                salida.await();
                try {
                    ventas.registrar(actor, new VentaRequest(
                            List.of(new ItemVentaRequest(producto, null, 1)), MetodoPago.TARJETA, null));
                    return true;
                } catch (ReglaNegocioException e) {
                    return false;
                }
            };
            resultados.add(hilos.submit(tarea));
        }
        salida.countDown();
        int exitosas = 0;
        for (Future<Boolean> f : resultados) {
            if (f.get()) {
                exitosas++;
            }
        }
        hilos.shutdown();

        assertThat(exitosas).isEqualTo(1);
        assertThat(stockEnBd(producto)).isZero();
    }

    @Test
    void permisosPorRol() throws Exception {
        String cajero = cajeroConCajaAbierta();
        enviar(get("/api/productos"), null, null).andExpect(status().isUnauthorized());
        enviar(get("/api/productos"), cajero, null).andExpect(status().isOk());
        enviar(post("/api/categorias"), cajero, Map.of("nombre", "No permitido")).andExpect(status().isForbidden());
        enviar(get("/api/reportes/tablero?desde=2026-11-01&hasta=2026-11-30"), cajero, null)
                .andExpect(status().isForbidden());
        enviar(get("/api/cajas"), cajero, null).andExpect(status().isForbidden());
    }

    @Test
    void ventaPorCodigoDeBarrasYPagoInsuficiente() throws Exception {
        long producto = productoConStock("Leche 1 L", "3300", "4200", 10, 2);
        String codigo = leer(enviar(get("/api/productos/" + producto), tokenAdmin(), null)).get("codigoBarras").asText();
        String cajero = cajeroConCajaAbierta();

        enviar(get("/api/productos/codigo/" + codigo), cajero, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(producto));
        enviar(post("/api/ventas"), cajero, venta(MetodoPago.EFECTIVO, 4000, Map.of("codigoBarras", codigo, "cantidad", 1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("PAGO_INSUFICIENTE"));
        enviar(post("/api/ventas"), cajero, venta(MetodoPago.EFECTIVO, 5000, Map.of("codigoBarras", codigo, "cantidad", 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cambio").value(800.0));
        assertThat(stockEnBd(producto)).isEqualTo(9);
    }
}
