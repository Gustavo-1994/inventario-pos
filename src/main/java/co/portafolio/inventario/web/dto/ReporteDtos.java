package co.portafolio.inventario.web.dto;

import java.math.BigDecimal;
import java.util.List;

public final class ReporteDtos {

    private ReporteDtos() {
    }

    public record VentasPeriodo(String periodo, long numeroVentas, BigDecimal total, BigDecimal costo,
            BigDecimal ganancia) {
    }

    public record ProductoVendido(long productoId, String codigoBarras, String nombre, long unidades,
            BigDecimal ingresos, BigDecimal ganancia) {
    }

    public record MargenCategoria(String categoria, BigDecimal ingresos, BigDecimal costo, BigDecimal ganancia,
            BigDecimal margenPorcentaje) {
    }

    public record ResumenVentas(long numeroVentas, BigDecimal total, BigDecimal costo, BigDecimal ganancia,
            BigDecimal ticketPromedio, long anuladas) {
    }

    public record Tablero(ResumenVentas resumen, BigDecimal margenPorcentaje, List<VentasPeriodo> porDia,
            List<ProductoVendido> masVendidos, List<ProductoVendido> menosVendidos,
            List<MargenCategoria> porCategoria) {
    }
}
