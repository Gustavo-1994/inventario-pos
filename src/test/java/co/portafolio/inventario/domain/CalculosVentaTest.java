package co.portafolio.inventario.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.portafolio.inventario.domain.CalculosVenta.Linea;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculosVentaTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private final List<Linea> lineas = List.of(
            new Linea(3, d("2500"), d("1800")),
            new Linea(1, d("4200.50"), d("3000")));

    @Test
    void totalCostoYGanancia() {
        assertThat(CalculosVenta.total(lineas)).isEqualByComparingTo("11700.50");
        assertThat(CalculosVenta.costoTotal(lineas)).isEqualByComparingTo("8400.00");
        assertThat(CalculosVenta.ganancia(d("11700.50"), d("8400"))).isEqualByComparingTo("3300.50");
    }

    @Test
    void ventaVaciaSumaCero() {
        assertThat(CalculosVenta.total(List.of())).isEqualByComparingTo("0");
    }

    @ParameterizedTest(name = "venta {0}, costo {1} → margen {2} %")
    @CsvSource({"11700.50, 8400, 28.2", "1000, 1000, 0.0", "1000, 0, 100.0", "1000, 1200, -20.0", "0, 0, 0.0"})
    void margenSobrePrecioDeVenta(String total, String costo, String esperado) {
        assertThat(CalculosVenta.margenPorcentaje(d(total), d(costo))).isEqualByComparingTo(esperado);
    }

    @Test
    void cambio() {
        assertThat(CalculosVenta.cambio(d("11700.50"), d("20000"))).isEqualByComparingTo("8299.50");
        assertThat(CalculosVenta.cambio(d("100"), d("100"))).isEqualByComparingTo("0");
        assertThat(CalculosVenta.cambio(d("100"), null)).isEqualByComparingTo("0");
        assertThatThrownBy(() -> CalculosVenta.cambio(d("100"), d("99.99"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lineaInvalida() {
        assertThatThrownBy(() -> new Linea(0, d("1"), d("1"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Linea(1, d("-1"), d("1"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void redondeoAMonedaConDosDecimales() {
        assertThat(new Linea(3, d("0.335"), d("0")).subtotal()).isEqualTo(d("1.01"));
    }
}
