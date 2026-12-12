package co.portafolio.inventario.service;

import co.portafolio.inventario.config.AppProperties;
import co.portafolio.inventario.domain.CalculosVenta;
import co.portafolio.inventario.domain.Producto;
import co.portafolio.inventario.domain.ReglasInventario;
import co.portafolio.inventario.exception.ConflictoException;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.repository.ProductoRepository;
import co.portafolio.inventario.web.dto.ProductoDtos.AlertaProducto;
import co.portafolio.inventario.web.dto.ProductoDtos.AlertasResponse;
import co.portafolio.inventario.web.dto.ProductoDtos.ProductoRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.ProductoResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final CatalogoService catalogo;
    private final Clock reloj;
    private final int diasAlerta;

    public ProductoService(ProductoRepository productos, CatalogoService catalogo, Clock reloj, AppProperties props) {
        this.productos = productos;
        this.catalogo = catalogo;
        this.reloj = reloj;
        this.diasAlerta = props.alertas().diasVencimiento();
    }

    public static ProductoResponse aRespuesta(Producto p) {
        return new ProductoResponse(p.getId(), p.getCodigoBarras(), p.getNombre(), p.getCategoria().getId(),
                p.getCategoria().getNombre(), p.getPrecioCompra(), p.getPrecioVenta(),
                CalculosVenta.margenPorcentaje(p.getPrecioVenta(), p.getPrecioCompra()),
                p.getStock(), p.getStockMinimo(), p.getFechaVencimiento(), p.isActivo(),
                ReglasInventario.stockBajo(p.getStock(), p.getStockMinimo()));
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> buscar(String q, Long categoriaId, boolean soloActivos) {
        String filtro = q == null || q.isBlank() ? null : q.trim();
        return productos.buscar(filtro, categoriaId, soloActivos).stream().map(ProductoService::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse porCodigo(String codigo) {
        return productos.findByCodigoBarras(codigo.trim()).map(ProductoService::aRespuesta)
                .orElseThrow(() -> new NoEncontradoException("No hay un producto con el código " + codigo));
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return aRespuesta(entidad(id));
    }

    Producto entidad(Long id) {
        Producto p = productos.findById(id).orElseThrow(() -> new NoEncontradoException("Producto no encontrado"));
        p.getCategoria().getNombre();
        return p;
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest r) {
        if (productos.existsByCodigoBarras(r.codigoBarras())) {
            throw new ConflictoException("CODIGO_DUPLICADO", "Ya existe un producto con ese código de barras");
        }
        Producto p = new Producto();
        p.setStock(0);
        aplicar(p, r);
        return aRespuesta(productos.save(p));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest r) {
        Producto p = entidad(id);
        if (!p.getCodigoBarras().equals(r.codigoBarras()) && productos.existsByCodigoBarras(r.codigoBarras())) {
            throw new ConflictoException("CODIGO_DUPLICADO", "Ya existe un producto con ese código de barras");
        }
        aplicar(p, r);
        return aRespuesta(p);
    }

    private void aplicar(Producto p, ProductoRequest r) {
        p.setCodigoBarras(r.codigoBarras().trim());
        p.setNombre(r.nombre().trim());
        p.setCategoria(catalogo.categoria(r.categoriaId()));
        p.setPrecioCompra(CalculosVenta.dinero(r.precioCompra()));
        p.setPrecioVenta(CalculosVenta.dinero(r.precioVenta()));
        p.setStockMinimo(r.stockMinimo());
        p.setFechaVencimiento(r.fechaVencimiento());
        p.setActivo(r.activo() == null || r.activo());
    }

    @Transactional(readOnly = true)
    public AlertasResponse alertas() {
        LocalDate hoy = LocalDate.now(reloj);
        List<Producto> conFecha = productos.conVencimientoHasta(hoy.plusDays(diasAlerta));
        return new AlertasResponse(
                diasAlerta,
                productos.conStockBajo().stream().map(p -> alerta(p, hoy)).toList(),
                conFecha.stream().filter(p -> ReglasInventario.porVencer(p.getFechaVencimiento(), hoy, diasAlerta))
                        .map(p -> alerta(p, hoy)).toList(),
                conFecha.stream().filter(p -> ReglasInventario.vencido(p.getFechaVencimiento(), hoy))
                        .map(p -> alerta(p, hoy)).toList());
    }

    private static AlertaProducto alerta(Producto p, LocalDate hoy) {
        Long dias = p.getFechaVencimiento() == null ? null : ChronoUnit.DAYS.between(hoy, p.getFechaVencimiento());
        return new AlertaProducto(p.getId(), p.getCodigoBarras(), p.getNombre(), p.getStock(), p.getStockMinimo(),
                p.getFechaVencimiento(), dias);
    }
}
