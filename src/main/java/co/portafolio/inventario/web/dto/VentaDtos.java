package co.portafolio.inventario.web.dto;

import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.DetalleVenta;
import co.portafolio.inventario.domain.EstadoCaja;
import co.portafolio.inventario.domain.EstadoVenta;
import co.portafolio.inventario.domain.MetodoPago;
import co.portafolio.inventario.domain.Venta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class VentaDtos {

    private VentaDtos() {
    }

    public record ItemVentaRequest(Long productoId, @Size(max = 40) String codigoBarras, @Min(1) @Max(10000) int cantidad) {
    }

    public record VentaRequest(
            @NotEmpty @Size(max = 200) List<@Valid ItemVentaRequest> items,
            @NotNull MetodoPago metodoPago,
            @DecimalMin("0.00") BigDecimal montoRecibido) {
    }

    public record AnulacionRequest(@NotBlank @Size(min = 5, max = 200) String motivo) {
    }

    public record DetalleResponse(Long productoId, String codigoBarras, String producto, int cantidad,
            BigDecimal precioUnitario, BigDecimal subtotal) {

        public static DetalleResponse de(DetalleVenta d) {
            return new DetalleResponse(d.getProducto().getId(), d.getProducto().getCodigoBarras(),
                    d.getProducto().getNombre(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal());
        }
    }

    public record VentaResponse(
            Long id, LocalDateTime fecha, Long cajaId, String cajero, MetodoPago metodoPago,
            BigDecimal total, BigDecimal montoRecibido, BigDecimal cambio, EstadoVenta estado,
            String motivoAnulacion, LocalDateTime anuladaEn, List<DetalleResponse> detalles) {

        public static VentaResponse de(Venta v) {
            return new VentaResponse(v.getId(), v.getFecha(), v.getCaja().getId(), v.getCajero().getNombre(),
                    v.getMetodoPago(), v.getTotal(), v.getMontoRecibido(), v.getCambio(), v.getEstado(),
                    v.getMotivoAnulacion(), v.getAnuladaEn(), v.getDetalles().stream().map(DetalleResponse::de).toList());
        }
    }

    public record VentaResumenResponse(Long id, LocalDateTime fecha, String cajero, MetodoPago metodoPago,
            BigDecimal total, EstadoVenta estado) {

        public static VentaResumenResponse de(Venta v) {
            return new VentaResumenResponse(v.getId(), v.getFecha(), v.getCajero().getNombre(), v.getMetodoPago(),
                    v.getTotal(), v.getEstado());
        }
    }

    public record AbrirCajaRequest(@NotNull @DecimalMin("0.00") BigDecimal montoInicial) {
    }

    public record CerrarCajaRequest(@NotNull @DecimalMin("0.00") BigDecimal montoContado) {
    }

    public record CajaResponse(
            Long id, Long cajeroId, String cajero, EstadoCaja estado, LocalDateTime abiertaEn, BigDecimal montoInicial,
            LocalDateTime cerradaEn, String cerradaPor, BigDecimal montoEsperado, BigDecimal montoContado,
            BigDecimal diferencia) {

        public static CajaResponse de(Caja c) {
            return new CajaResponse(c.getId(), c.getCajero().getId(), c.getCajero().getNombre(), c.getEstado(),
                    c.getAbiertaEn(), c.getMontoInicial(), c.getCerradaEn(),
                    c.getCerradaPor() == null ? null : c.getCerradaPor().getNombre(),
                    c.getMontoEsperado(), c.getMontoContado(), c.getDiferencia());
        }
    }

    public record ResumenCaja(CajaResponse caja, BigDecimal efectivoEsperado, Map<MetodoPago, BigDecimal> totalPorMetodo,
            Map<MetodoPago, Long> ventasPorMetodo, long anuladas) {
    }
}
