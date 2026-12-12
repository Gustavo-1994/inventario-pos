package co.portafolio.inventario.web.dto;

import co.portafolio.inventario.domain.Categoria;
import co.portafolio.inventario.domain.EntradaInventario;
import co.portafolio.inventario.domain.Producto;
import co.portafolio.inventario.domain.Proveedor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ProductoDtos {

    private ProductoDtos() {
    }

    public record CategoriaRequest(@NotBlank @Size(max = 80) String nombre) {
    }

    public record CategoriaResponse(Long id, String nombre) {

        public static CategoriaResponse de(Categoria c) {
            return new CategoriaResponse(c.getId(), c.getNombre());
        }
    }

    public record ProveedorRequest(
            @NotBlank @Size(max = 120) String nombre,
            @Size(max = 20) String nit,
            @Size(max = 30) String telefono,
            @Email @Size(max = 120) String email,
            Boolean activo) {
    }

    public record ProveedorResponse(Long id, String nombre, String nit, String telefono, String email, boolean activo) {

        public static ProveedorResponse de(Proveedor p) {
            return new ProveedorResponse(p.getId(), p.getNombre(), p.getNit(), p.getTelefono(), p.getEmail(),
                    p.isActivo());
        }
    }

    public record ProductoRequest(
            @NotBlank @Pattern(regexp = "^[0-9A-Za-z-]{3,40}$", message = "solo letras, números y guiones (3 a 40)")
            String codigoBarras,
            @NotBlank @Size(max = 150) String nombre,
            @NotNull Long categoriaId,
            @NotNull @DecimalMin("0.00") BigDecimal precioCompra,
            @NotNull @DecimalMin("0.00") BigDecimal precioVenta,
            @Min(0) @Max(100000) int stockMinimo,
            LocalDate fechaVencimiento,
            Boolean activo) {
    }

    public record ProductoResponse(
            Long id, String codigoBarras, String nombre, Long categoriaId, String categoria,
            BigDecimal precioCompra, BigDecimal precioVenta, BigDecimal margenPorcentaje,
            int stock, int stockMinimo, LocalDate fechaVencimiento, boolean activo, boolean stockBajo) {
    }

    public record ItemEntradaRequest(
            @NotNull Long productoId,
            @Min(1) @Max(100000) int cantidad,
            @NotNull @DecimalMin("0.00") BigDecimal costoUnitario,
            LocalDate fechaVencimiento) {
    }

    public record EntradaRequest(
            @NotNull Long proveedorId,
            @NotEmpty @Size(max = 200) List<@Valid ItemEntradaRequest> items,
            @Size(max = 200) String observacion) {
    }

    public record EntradaResponse(
            Long id, LocalDateTime fecha, Long productoId, String producto, String proveedor, String usuario,
            int cantidad, BigDecimal costoUnitario, LocalDate fechaVencimiento, String observacion) {

        public static EntradaResponse de(EntradaInventario e) {
            return new EntradaResponse(e.getId(), e.getFecha(), e.getProducto().getId(), e.getProducto().getNombre(),
                    e.getProveedor().getNombre(), e.getUsuario().getNombre(), e.getCantidad(), e.getCostoUnitario(),
                    e.getFechaVencimiento(), e.getObservacion());
        }
    }

    public record AlertaProducto(Long id, String codigoBarras, String nombre, int stock, int stockMinimo,
            LocalDate fechaVencimiento, Long diasParaVencer) {
    }

    public record AlertasResponse(int diasAnticipacion, List<AlertaProducto> stockBajo,
            List<AlertaProducto> porVencer, List<AlertaProducto> vencidos) {
    }
}
