package co.portafolio.inventario.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.portafolio.inventario.repository.ReporteRepository;
import co.portafolio.inventario.web.dto.ReporteDtos.MargenCategoria;
import co.portafolio.inventario.web.dto.ReporteDtos.ProductoVendido;
import co.portafolio.inventario.web.dto.ReporteDtos.ResumenVentas;
import co.portafolio.inventario.web.dto.ReporteDtos.VentasPeriodo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

@Sql(scripts = "/sql/datos_reportes.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class ProcedimientosIntegracionTest extends IntegracionBase {

    private static final LocalDate DESDE = LocalDate.of(2026, 10, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 10, 31);

    @Autowired ReporteRepository reportes;

    @Test
    void ventasPorDiaExcluyeAnuladasYRespetaLimites() {
        List<VentasPeriodo> dias = reportes.ventasPorDia(DESDE, HASTA);
        assertThat(dias).extracting(VentasPeriodo::periodo, VentasPeriodo::numeroVentas)
                .containsExactly(tuple("2026-10-05", 2L), tuple("2026-10-06", 1L));
        assertThat(dias.get(0).total()).isEqualByComparingTo("7000");
        assertThat(dias.get(0).costo()).isEqualByComparingTo("4500");
        assertThat(dias.get(0).ganancia()).isEqualByComparingTo("2500");
        assertThat(dias.get(1).total()).isEqualByComparingTo("6000");
    }

    @Test
    void ventaDelUltimoSegundoDelDiaQuedaEnEseDia() {
        List<VentasPeriodo> dia = reportes.ventasPorDia(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 30));
        assertThat(dia).singleElement().extracting(VentasPeriodo::numeroVentas).isEqualTo(1L);
    }

    @Test
    void ventasPorMes() {
        List<VentasPeriodo> meses = reportes.ventasPorMes(2026);
        assertThat(meses).filteredOn(m -> m.periodo().equals("9") || m.periodo().equals("10"))
                .extracting(VentasPeriodo::periodo, VentasPeriodo::numeroVentas)
                .containsExactly(tuple("9", 1L), tuple("10", 3L));
        VentasPeriodo octubre = meses.stream().filter(m -> m.periodo().equals("10")).findFirst().orElseThrow();
        assertThat(octubre.total()).isEqualByComparingTo("13000");
        assertThat(octubre.ganancia()).isEqualByComparingTo("4500");
    }

    @Test
    void productosMasVendidos() {
        List<ProductoVendido> top = reportes.masVendidos(DESDE, HASTA, 10);
        assertThat(top).extracting(ProductoVendido::codigoBarras, ProductoVendido::unidades)
                .containsExactly(tuple("R-A", 6L), tuple("R-B", 1L), tuple("R-C", 1L));
        assertThat(top.get(0).ingresos()).isEqualByComparingTo("9000");
        assertThat(top.get(0).ganancia()).isEqualByComparingTo("3000");
        assertThat(reportes.masVendidos(DESDE, HASTA, 1)).hasSize(1);
    }

    @Test
    void productosMenosVendidosIncluyeLosQueNoSeVendieron() {
        List<ProductoVendido> conDatos = reportes.menosVendidos(DESDE, HASTA, 100).stream()
                .filter(p -> p.codigoBarras().startsWith("R-")).toList();
        assertThat(conDatos).extracting(ProductoVendido::codigoBarras, ProductoVendido::unidades)
                .containsExactly(tuple("R-D", 0L), tuple("R-B", 1L), tuple("R-C", 1L), tuple("R-A", 6L));
        assertThat(conDatos.get(0).ingresos()).isEqualByComparingTo("0");
    }

    @Test
    void margenPorCategoria() {
        List<MargenCategoria> categorias = reportes.margenPorCategoria(DESDE, HASTA);
        assertThat(categorias).extracting(MargenCategoria::categoria).containsExactly("Bebidas R", "Aseo R");
        MargenCategoria bebidas = categorias.get(0);
        assertThat(bebidas.ingresos()).isEqualByComparingTo("12000");
        assertThat(bebidas.costo()).isEqualByComparingTo("8000");
        assertThat(bebidas.ganancia()).isEqualByComparingTo("4000");
        assertThat(bebidas.margenPorcentaje()).isEqualByComparingTo("33.3");
        assertThat(categorias.get(1).margenPorcentaje()).isEqualByComparingTo("50.0");
    }

    @Test
    void resumen() {
        ResumenVentas r = reportes.resumen(DESDE, HASTA);
        assertThat(r.numeroVentas()).isEqualTo(3);
        assertThat(r.total()).isEqualByComparingTo("13000");
        assertThat(r.costo()).isEqualByComparingTo("8500");
        assertThat(r.ganancia()).isEqualByComparingTo("4500");
        assertThat(r.ticketPromedio()).isEqualByComparingTo("4333.33");
        assertThat(r.anuladas()).isEqualTo(1);
    }

    @Test
    void rangoSinVentasDevuelveCeros() {
        ResumenVentas r = reportes.resumen(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31));
        assertThat(r.numeroVentas()).isZero();
        assertThat(r.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(reportes.margenPorCategoria(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31))).isEmpty();
    }

    @Test
    void tableroPorApi() throws Exception {
        enviar(get("/api/reportes/tablero?desde=2026-10-01&hasta=2026-10-31&limite=3"), tokenAdmin(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumen.numeroVentas").value(3))
                .andExpect(jsonPath("$.margenPorcentaje").value(34.6))
                .andExpect(jsonPath("$.porDia.length()").value(2))
                .andExpect(jsonPath("$.masVendidos[0].codigoBarras").value("R-A"));
        enviar(get("/api/reportes/tablero?desde=2026-10-31&hasta=2026-10-01"), tokenAdmin(), null)
                .andExpect(status().isUnprocessableEntity());
    }
}
