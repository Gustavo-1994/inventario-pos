package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.EntradaInventario;
import co.portafolio.inventario.domain.Producto;
import co.portafolio.inventario.domain.Proveedor;
import co.portafolio.inventario.domain.ReglasInventario;
import co.portafolio.inventario.domain.Usuario;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.EntradaInventarioRepository;
import co.portafolio.inventario.repository.ProductoRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.web.dto.ProductoDtos.EntradaRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.ItemEntradaRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntradaService {

    private final EntradaInventarioRepository entradas;
    private final ProductoRepository productos;
    private final CatalogoService catalogo;
    private final UsuarioService usuarios;
    private final Clock reloj;

    public EntradaService(EntradaInventarioRepository entradas, ProductoRepository productos, CatalogoService catalogo,
            UsuarioService usuarios, Clock reloj) {
        this.entradas = entradas;
        this.productos = productos;
        this.catalogo = catalogo;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional
    public List<EntradaInventario> registrar(UsuarioAutenticado actor, EntradaRequest r) {
        Proveedor proveedor = catalogo.proveedor(r.proveedorId());
        if (!proveedor.isActivo()) {
            throw new ReglaNegocioException("PROVEEDOR_INACTIVO", "El proveedor está inactivo");
        }
        Usuario usuario = usuarios.obtener(actor.id());
        List<Long> ids = r.items().stream().map(ItemEntradaRequest::productoId).distinct().toList();
        Map<Long, Producto> bloqueados = productos.bloquear(ids).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<EntradaInventario> registradas = new ArrayList<>();
        for (ItemEntradaRequest item : r.items()) {
            Producto p = bloqueados.get(item.productoId());
            if (p == null) {
                throw new NoEncontradoException("Producto " + item.productoId() + " no encontrado");
            }
            if (item.fechaVencimiento() != null && item.fechaVencimiento().isBefore(LocalDate.now(reloj))) {
                throw new ReglaNegocioException("ENTRADA_VENCIDA", "La mercancía de " + p.getNombre() + " ya está vencida");
            }
            p.setPrecioCompra(ReglasInventario.costoPromedio(
                    p.getStock(), p.getPrecioCompra(), item.cantidad(), item.costoUnitario()));
            p.setFechaVencimiento(ReglasInventario.vencimientoTrasEntrada(
                    p.getStock(), p.getFechaVencimiento(), item.fechaVencimiento()));
            p.setStock(p.getStock() + item.cantidad());

            EntradaInventario e = new EntradaInventario();
            e.setProducto(p);
            e.setProveedor(proveedor);
            e.setUsuario(usuario);
            e.setCantidad(item.cantidad());
            e.setCostoUnitario(item.costoUnitario());
            e.setFechaVencimiento(item.fechaVencimiento());
            e.setFecha(ahora);
            e.setObservacion(r.observacion());
            registradas.add(entradas.save(e));
        }
        return registradas;
    }

    @Transactional(readOnly = true)
    public List<EntradaInventario> listar(LocalDate desde, LocalDate hasta) {
        return entradas.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(
                desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }
}
