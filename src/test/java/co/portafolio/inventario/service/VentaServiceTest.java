package co.portafolio.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.DetalleVenta;
import co.portafolio.inventario.domain.EstadoCaja;
import co.portafolio.inventario.domain.EstadoVenta;
import co.portafolio.inventario.domain.MetodoPago;
import co.portafolio.inventario.domain.Producto;
import co.portafolio.inventario.domain.Rol;
import co.portafolio.inventario.domain.Usuario;
import co.portafolio.inventario.domain.Venta;
import co.portafolio.inventario.repository.ProductoRepository;
import co.portafolio.inventario.repository.VentaRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.web.dto.VentaDtos.ItemVentaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.VentaRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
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
class VentaServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 19, 10, 0);
    private static final UsuarioAutenticado CAJERO = new UsuarioAutenticado(2L, "c@t.co", Rol.CAJERO);
    private static final UsuarioAutenticado ADMIN = new UsuarioAutenticado(1L, "a@t.co", Rol.ADMIN);

    @Mock VentaRepository ventas;
    @Mock ProductoRepository productos;
    @Mock CajaService cajas;
    @Mock UsuarioService usuarios;

    private VentaService servicio;
    private Producto arroz;
    private Producto aceite;
    private Caja caja;
    private Usuario cajero;

    @BeforeEach
    void preparar() {
        servicio = new VentaService(ventas, productos, cajas, usuarios,
                Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA));
        arroz = producto(1L, "Arroz", "2100", "2800", 10);
        aceite = producto(2L, "Aceite", "8200", "10500", 1);
        cajero = new Usuario();
        cajero.setId(2L);
        cajero.setNombre("Camila");
        caja = new Caja();
        caja.setId(7L);
        caja.setCajero(cajero);
        caja.setEstado(EstadoCaja.ABIERTA);

        when(cajas.abiertaDe(2L)).thenReturn(Optional.of(caja));
        when(usuarios.obtener(any())).thenReturn(cajero);
        when(productos.bloquear(anyCollection())).thenReturn(List.of(arroz, aceite));
        when(ventas.save(any(Venta.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static Producto producto(Long id, String nombre, String costo, String precio, int stock) {
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setCodigoBarras("C" + id);
        p.setPrecioCompra(new BigDecimal(costo));
        p.setPrecioVenta(new BigDecimal(precio));
        p.setStock(stock);
        p.setActivo(true);
        return p;
    }

    private static VentaRequest venta(MetodoPago metodo, BigDecimal recibido, ItemVentaRequest... items) {
        return new VentaRequest(List.of(items), metodo, recibido);
    }

    @Test
    void ventaDescuentaStockYCalculaTotales() {
        Venta v = servicio.registrar(CAJERO, venta(MetodoPago.EFECTIVO, new BigDecimal("20000"),
                new ItemVentaRequest(1L, null, 2), new ItemVentaRequest(2L, null, 1)));

        assertThat(v.getTotal()).isEqualByComparingTo("16100");
        assertThat(v.getCostoTotal()).isEqualByComparingTo("12400");
        assertThat(v.getCambio()).isEqualByComparingTo("3900");
        assertThat(v.getDetalles()).hasSize(2);
        assertThat(arroz.getStock()).isEqualTo(8);
        assertThat(aceite.getStock()).isZero();
        assertThat(v.getCaja()).isSameAs(caja);
    }

    @Test
    void itemsRepetidosSeAgrupan() {
        Venta v = servicio.registrar(CAJERO, venta(MetodoPago.TARJETA, null,
                new ItemVentaRequest(1L, null, 2), new ItemVentaRequest(1L, null, 3)));
        assertThat(v.getDetalles()).singleElement().extracting(DetalleVenta::getCantidad).isEqualTo(5);
        assertThat(arroz.getStock()).isEqualTo(5);
        assertThat(v.getMontoRecibido()).isNull();
    }

    @Test
    void noSeVendeMasDeLoQueHay() {
        assertThatThrownBy(() -> servicio.registrar(CAJERO, venta(MetodoPago.EFECTIVO, null,
                new ItemVentaRequest(2L, null, 2))))
                .hasFieldOrPropertyWithValue("codigo", "STOCK_INSUFICIENTE")
                .hasMessageContaining("disponible 1");
        verify(ventas, never()).save(any());
    }

    @Test
    void venderExactamenteElStockDisponibleEsValido() {
        servicio.registrar(CAJERO, venta(MetodoPago.TARJETA, null, new ItemVentaRequest(2L, null, 1)));
        assertThat(aceite.getStock()).isZero();
    }

    @Test
    void sinCajaAbiertaNoSeVende() {
        when(cajas.abiertaDe(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.registrar(CAJERO, venta(MetodoPago.TARJETA, null,
                new ItemVentaRequest(1L, null, 1)))).hasFieldOrPropertyWithValue("codigo", "SIN_CAJA_ABIERTA");
    }

    @Test
    void productoVencidoNoSeVende() {
        arroz.setFechaVencimiento(LocalDate.of(2026, 11, 18));
        assertThatThrownBy(() -> servicio.registrar(CAJERO, venta(MetodoPago.TARJETA, null,
                new ItemVentaRequest(1L, null, 1)))).hasFieldOrPropertyWithValue("codigo", "PRODUCTO_VENCIDO");
    }

    @Test
    void pagoEnEfectivoInsuficienteSeRechaza() {
        assertThatThrownBy(() -> servicio.registrar(CAJERO, venta(MetodoPago.EFECTIVO, new BigDecimal("2000"),
                new ItemVentaRequest(1L, null, 1)))).hasFieldOrPropertyWithValue("codigo", "PAGO_INSUFICIENTE");
    }

    @Test
    void itemPorCodigoDeBarras() {
        when(productos.findByCodigoBarras("C1")).thenReturn(Optional.of(arroz));
        Venta v = servicio.registrar(CAJERO, venta(MetodoPago.TARJETA, null, new ItemVentaRequest(null, "C1", 1)));
        assertThat(v.getTotal()).isEqualByComparingTo("2800");
    }

    private Venta ventaCompletada(Caja deCaja) {
        Venta v = new Venta();
        v.setId(50L);
        v.setCaja(deCaja);
        v.setCajero(cajero);
        v.setEstado(EstadoVenta.COMPLETADA);
        DetalleVenta d = new DetalleVenta();
        d.setProducto(arroz);
        d.setCantidad(4);
        v.agregarDetalle(d);
        return v;
    }

    @Test
    void anularDevuelveUnidadesYRegistraMotivo() {
        when(ventas.conDetalle(50L)).thenReturn(Optional.of(ventaCompletada(caja)));
        Venta v = servicio.anular(CAJERO, 50L, "  Cliente devolvió  ");
        assertThat(arroz.getStock()).isEqualTo(14);
        assertThat(v.getEstado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(v.getMotivoAnulacion()).isEqualTo("Cliente devolvió");
        assertThat(v.getAnuladaEn()).isEqualTo(AHORA);
    }

    @Test
    void noSeAnulaDosVeces() {
        Venta v = ventaCompletada(caja);
        v.setEstado(EstadoVenta.ANULADA);
        when(ventas.conDetalle(50L)).thenReturn(Optional.of(v));
        assertThatThrownBy(() -> servicio.anular(ADMIN, 50L, "Otra vez")).hasFieldOrPropertyWithValue("codigo", "VENTA_YA_ANULADA");
    }

    @Test
    void cajeroNoAnulaVentasDeCajaCerrada() {
        Caja cerrada = new Caja();
        cerrada.setEstado(EstadoCaja.CERRADA);
        cerrada.setCajero(cajero);
        when(ventas.conDetalle(50L)).thenReturn(Optional.of(ventaCompletada(cerrada)));
        assertThatThrownBy(() -> servicio.anular(CAJERO, 50L, "Error de cobro")).isInstanceOf(AccessDeniedException.class);
        assertThat(arroz.getStock()).isEqualTo(10);
    }

    @Test
    void adminAnulaVentasDeCajaCerrada() {
        Caja cerrada = new Caja();
        cerrada.setEstado(EstadoCaja.CERRADA);
        when(ventas.conDetalle(50L)).thenReturn(Optional.of(ventaCompletada(cerrada)));
        servicio.anular(ADMIN, 50L, "Error de cobro");
        assertThat(arroz.getStock()).isEqualTo(14);
    }
}
