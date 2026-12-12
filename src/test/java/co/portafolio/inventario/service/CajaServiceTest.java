package co.portafolio.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.EstadoCaja;
import co.portafolio.inventario.domain.Rol;
import co.portafolio.inventario.domain.Usuario;
import co.portafolio.inventario.repository.CajaRepository;
import co.portafolio.inventario.repository.VentaRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CajaServiceTest {

    @Mock CajaRepository cajas;
    @Mock VentaRepository ventas;
    @Mock UsuarioService usuarios;

    private CajaService servicio;
    private Caja caja;

    @BeforeEach
    void preparar() {
        servicio = new CajaService(cajas, ventas, usuarios,
                Clock.fixed(Instant.parse("2026-11-19T23:00:00Z"), ZoneId.of("America/Bogota")));
        Usuario cajero = new Usuario();
        cajero.setId(2L);
        caja = new Caja();
        caja.setId(7L);
        caja.setCajero(cajero);
        caja.setEstado(EstadoCaja.ABIERTA);
        caja.setMontoInicial(new BigDecimal("50000.00"));
        when(cajas.bloquear(7L)).thenReturn(Optional.of(caja));
        when(ventas.totalEfectivo(7L)).thenReturn(new BigDecimal("120000.00"));
        when(usuarios.obtener(any())).thenReturn(cajero);
    }

    @Test
    void cierreCalculaEsperadoYFaltante() {
        servicio.cerrar(new UsuarioAutenticado(2L, "c@t.co", Rol.CAJERO), 7L, new BigDecimal("168500"));
        assertThat(caja.getMontoEsperado()).isEqualByComparingTo("170000");
        assertThat(caja.getDiferencia()).isEqualByComparingTo("-1500");
        assertThat(caja.getEstado()).isEqualTo(EstadoCaja.CERRADA);
        assertThat(caja.getCerradaEn()).isNotNull();
    }

    @Test
    void cierreCuadrado() {
        servicio.cerrar(new UsuarioAutenticado(1L, "a@t.co", Rol.ADMIN), 7L, new BigDecimal("170000"));
        assertThat(caja.getDiferencia()).isEqualByComparingTo("0");
    }

    @Test
    void otroCajeroNoPuedeCerrar() {
        assertThatThrownBy(() -> servicio.cerrar(new UsuarioAutenticado(3L, "o@t.co", Rol.CAJERO), 7L, BigDecimal.TEN))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(caja.getEstado()).isEqualTo(EstadoCaja.ABIERTA);
    }

    @Test
    void noSeCierraDosVeces() {
        caja.setEstado(EstadoCaja.CERRADA);
        assertThatThrownBy(() -> servicio.cerrar(new UsuarioAutenticado(2L, "c@t.co", Rol.CAJERO), 7L, BigDecimal.TEN))
                .hasFieldOrPropertyWithValue("codigo", "CAJA_CERRADA");
    }

    @Test
    void noSeAbreUnaSegundaCaja() {
        when(cajas.existsByCajeroIdAndEstado(2L, EstadoCaja.ABIERTA)).thenReturn(true);
        assertThatThrownBy(() -> servicio.abrir(new UsuarioAutenticado(2L, "c@t.co", Rol.CAJERO), BigDecimal.ZERO))
                .hasFieldOrPropertyWithValue("codigo", "CAJA_YA_ABIERTA");
    }
}
