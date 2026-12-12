package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.CalculosVenta;
import co.portafolio.inventario.domain.CalculosVenta.Linea;
import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.DetalleVenta;
import co.portafolio.inventario.domain.EstadoCaja;
import co.portafolio.inventario.domain.EstadoVenta;
import co.portafolio.inventario.domain.MetodoPago;
import co.portafolio.inventario.domain.Producto;
import co.portafolio.inventario.domain.ReglasInventario;
import co.portafolio.inventario.domain.Venta;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.ProductoRepository;
import co.portafolio.inventario.repository.VentaRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.web.dto.VentaDtos.ItemVentaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.VentaRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VentaService {

    private final VentaRepository ventas;
    private final ProductoRepository productos;
    private final CajaService cajas;
    private final UsuarioService usuarios;
    private final Clock reloj;

    public VentaService(VentaRepository ventas, ProductoRepository productos, CajaService cajas,
            UsuarioService usuarios, Clock reloj) {
        this.ventas = ventas;
        this.productos = productos;
        this.cajas = cajas;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional
    public Venta registrar(UsuarioAutenticado actor, VentaRequest r) {
        Caja caja = cajas.abiertaDe(actor.id())
                .orElseThrow(() -> new ReglaNegocioException("SIN_CAJA_ABIERTA", "Abra la caja antes de vender"));

        Map<Long, Integer> cantidades = agruparPorProducto(r.items());
        Map<Long, Producto> bloqueados = productos.bloquear(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        LocalDate hoy = LocalDate.now(reloj);
        Venta v = new Venta();
        List<Linea> lineas = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
            Producto p = bloqueados.get(e.getKey());
            int cantidad = e.getValue();
            if (p == null || !p.isActivo()) {
                throw new NoEncontradoException("Producto " + e.getKey() + " no disponible");
            }
            if (ReglasInventario.vencido(p.getFechaVencimiento(), hoy)) {
                throw new ReglaNegocioException("PRODUCTO_VENCIDO", p.getNombre() + " está vencido");
            }
            if (!ReglasInventario.hayStock(p.getStock(), cantidad)) {
                throw new ReglaNegocioException("STOCK_INSUFICIENTE",
                        "Stock insuficiente de " + p.getNombre() + ": disponible " + p.getStock() + ", solicitado " + cantidad);
            }
            Linea linea = new Linea(cantidad, p.getPrecioVenta(), p.getPrecioCompra());
            lineas.add(linea);
            p.setStock(p.getStock() - cantidad);

            DetalleVenta d = new DetalleVenta();
            d.setProducto(p);
            d.setCantidad(cantidad);
            d.setPrecioUnitario(p.getPrecioVenta());
            d.setCostoUnitario(p.getPrecioCompra());
            d.setSubtotal(linea.subtotal());
            v.agregarDetalle(d);
        }

        BigDecimal total = CalculosVenta.total(lineas);
        v.setCaja(caja);
        v.setCajero(usuarios.obtener(actor.id()));
        v.setFecha(LocalDateTime.now(reloj));
        v.setMetodoPago(r.metodoPago());
        v.setTotal(total);
        v.setCostoTotal(CalculosVenta.costoTotal(lineas));
        if (r.metodoPago() == MetodoPago.EFECTIVO) {
            BigDecimal recibido = r.montoRecibido() == null ? total : CalculosVenta.dinero(r.montoRecibido());
            if (recibido.compareTo(total) < 0) {
                throw new ReglaNegocioException("PAGO_INSUFICIENTE", "El monto recibido es menor que el total");
            }
            v.setMontoRecibido(recibido);
            v.setCambio(CalculosVenta.cambio(total, recibido));
        }
        return ventas.save(v);
    }

    @Transactional
    public Venta anular(UsuarioAutenticado actor, Long ventaId, String motivo) {
        Venta v = ventas.conDetalle(ventaId).orElseThrow(() -> new NoEncontradoException("Venta no encontrada"));
        if (v.getEstado() == EstadoVenta.ANULADA) {
            throw new ReglaNegocioException("VENTA_YA_ANULADA", "La venta ya fue anulada");
        }
        boolean propiaYCajaAbierta = v.getCajero().getId().equals(actor.id())
                && v.getCaja().getEstado() == EstadoCaja.ABIERTA;
        if (!actor.esAdmin() && !propiaYCajaAbierta) {
            throw new AccessDeniedException("Solo un administrador puede anular esta venta");
        }
        List<Long> ids = v.getDetalles().stream().map(d -> d.getProducto().getId()).distinct().toList();
        Map<Long, Producto> bloqueados = productos.bloquear(ids).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        for (DetalleVenta d : v.getDetalles()) {
            Producto p = bloqueados.get(d.getProducto().getId());
            p.setStock(p.getStock() + d.getCantidad());
        }
        v.setEstado(EstadoVenta.ANULADA);
        v.setMotivoAnulacion(motivo.trim());
        v.setAnuladaEn(LocalDateTime.now(reloj));
        v.setAnuladaPor(usuarios.obtener(actor.id()));
        return v;
    }

    @Transactional(readOnly = true)
    public Venta obtener(UsuarioAutenticado actor, Long id) {
        Venta v = ventas.conDetalle(id).orElseThrow(() -> new NoEncontradoException("Venta no encontrada"));
        if (!actor.esAdmin() && !v.getCajero().getId().equals(actor.id())) {
            throw new AccessDeniedException("La venta pertenece a otro cajero");
        }
        return v;
    }

    @Transactional(readOnly = true)
    public List<Venta> listar(UsuarioAutenticado actor, LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("RANGO_INVALIDO", "La fecha final es anterior a la inicial");
        }
        return ventas.listar(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(), actor.esAdmin() ? null : actor.id());
    }

    private Map<Long, Integer> agruparPorProducto(List<ItemVentaRequest> items) {
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemVentaRequest i : items) {
            Long id = i.productoId();
            if (id == null) {
                if (i.codigoBarras() == null || i.codigoBarras().isBlank()) {
                    throw new ReglaNegocioException("ITEM_INVALIDO", "Cada ítem necesita productoId o codigoBarras");
                }
                id = productos.findByCodigoBarras(i.codigoBarras().trim()).map(Producto::getId)
                        .orElseThrow(() -> new NoEncontradoException("No hay un producto con el código " + i.codigoBarras()));
            }
            cantidades.merge(id, i.cantidad(), Integer::sum);
        }
        return cantidades;
    }
}
