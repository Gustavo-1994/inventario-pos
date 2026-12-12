package co.portafolio.inventario.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglasInventarioTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 19);

    @ParameterizedTest(name = "stock {0}, mínimo {1} → bajo {2}")
    @CsvSource({"5, 5, true", "4, 5, true", "6, 5, false", "0, 0, true"})
    void stockBajoIncluyeElMinimo(int stock, int minimo, boolean esperado) {
        assertThat(ReglasInventario.stockBajo(stock, minimo)).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "vence en {0} días → por vencer {1}")
    @CsvSource({"0, true", "1, true", "30, true", "31, false", "-1, false"})
    void porVencerEnLaVentana(int dias, boolean esperado) {
        assertThat(ReglasInventario.porVencer(HOY.plusDays(dias), HOY, 30)).isEqualTo(esperado);
    }

    @Test
    void vencido() {
        assertThat(ReglasInventario.vencido(HOY.minusDays(1), HOY)).isTrue();
        assertThat(ReglasInventario.vencido(HOY, HOY)).isFalse();
        assertThat(ReglasInventario.vencido(null, HOY)).isFalse();
        assertThat(ReglasInventario.porVencer(null, HOY, 30)).isFalse();
    }

    @ParameterizedTest(name = "stock {0}, pide {1} → {2}")
    @CsvSource({"3, 3, true", "3, 2, true", "2, 3, false", "0, 1, false", "5, 0, false"})
    void hayStock(int stock, int pedido, boolean esperado) {
        assertThat(ReglasInventario.hayStock(stock, pedido)).isEqualTo(esperado);
    }

    @Test
    void costoPromedioPonderado() {
        assertThat(ReglasInventario.costoPromedio(10, new BigDecimal("1000"), 10, new BigDecimal("1200")))
                .isEqualByComparingTo("1100.00");
        assertThat(ReglasInventario.costoPromedio(3, new BigDecimal("1000"), 1, new BigDecimal("2000")))
                .isEqualByComparingTo("1250.00");
        assertThat(ReglasInventario.costoPromedio(0, new BigDecimal("1000"), 5, new BigDecimal("1300")))
                .isEqualByComparingTo("1300.00");
        assertThatThrownBy(() -> ReglasInventario.costoPromedio(1, BigDecimal.ONE, 0, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void vencimientoTrasEntrada() {
        assertThat(ReglasInventario.vencimientoTrasEntrada(5, HOY, HOY.plusDays(10))).isEqualTo(HOY);
        assertThat(ReglasInventario.vencimientoTrasEntrada(5, HOY.plusDays(20), HOY.plusDays(10))).isEqualTo(HOY.plusDays(10));
        assertThat(ReglasInventario.vencimientoTrasEntrada(0, HOY, HOY.plusDays(10))).isEqualTo(HOY.plusDays(10));
        assertThat(ReglasInventario.vencimientoTrasEntrada(5, HOY, null)).isEqualTo(HOY);
        assertThat(ReglasInventario.vencimientoTrasEntrada(0, HOY, null)).isNull();
    }

    @Test
    void cuadreDeCaja() {
        BigDecimal esperado = CuadreCaja.esperado(new BigDecimal("50000"), new BigDecimal("100000"));
        assertThat(esperado).isEqualByComparingTo("150000");
        assertThat(CuadreCaja.diferencia(new BigDecimal("149000"), esperado)).isEqualByComparingTo("-1000");
        assertThat(CuadreCaja.diferencia(new BigDecimal("150500"), esperado)).isEqualByComparingTo("500");
        assertThat(CuadreCaja.puedeCerrar(2L, 2L, false)).isTrue();
        assertThat(CuadreCaja.puedeCerrar(3L, 2L, false)).isFalse();
        assertThat(CuadreCaja.puedeCerrar(3L, 2L, true)).isTrue();
    }
}
