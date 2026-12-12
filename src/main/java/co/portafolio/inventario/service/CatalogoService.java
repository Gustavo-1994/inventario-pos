package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.Categoria;
import co.portafolio.inventario.domain.Proveedor;
import co.portafolio.inventario.exception.ConflictoException;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.repository.CategoriaRepository;
import co.portafolio.inventario.repository.ProveedorRepository;
import co.portafolio.inventario.web.dto.ProductoDtos.CategoriaRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.ProveedorRequest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoService {

    private final CategoriaRepository categorias;
    private final ProveedorRepository proveedores;

    public CatalogoService(CategoriaRepository categorias, ProveedorRepository proveedores) {
        this.categorias = categorias;
        this.proveedores = proveedores;
    }

    @Transactional(readOnly = true)
    public List<Categoria> categorias() {
        return categorias.findAllByOrderByNombre();
    }

    @Transactional(readOnly = true)
    public Categoria categoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> new NoEncontradoException("Categoría no encontrada"));
    }

    @Transactional
    public Categoria crearCategoria(CategoriaRequest r) {
        if (categorias.existsByNombreIgnoreCase(r.nombre().trim())) {
            throw new ConflictoException("CATEGORIA_DUPLICADA", "Ya existe esa categoría");
        }
        Categoria c = new Categoria();
        c.setNombre(r.nombre().trim());
        return categorias.save(c);
    }

    @Transactional
    public Categoria renombrarCategoria(Long id, CategoriaRequest r) {
        Categoria c = categoria(id);
        if (!c.getNombre().equalsIgnoreCase(r.nombre().trim()) && categorias.existsByNombreIgnoreCase(r.nombre().trim())) {
            throw new ConflictoException("CATEGORIA_DUPLICADA", "Ya existe esa categoría");
        }
        c.setNombre(r.nombre().trim());
        return c;
    }

    @Transactional(readOnly = true)
    public List<Proveedor> proveedores() {
        return proveedores.findAllByOrderByNombre();
    }

    @Transactional(readOnly = true)
    public Proveedor proveedor(Long id) {
        return proveedores.findById(id).orElseThrow(() -> new NoEncontradoException("Proveedor no encontrado"));
    }

    @Transactional
    public Proveedor guardarProveedor(Long id, ProveedorRequest r) {
        Proveedor p = id == null ? new Proveedor() : proveedor(id);
        p.setNombre(r.nombre().trim());
        p.setNit(r.nit());
        p.setTelefono(r.telefono());
        p.setEmail(r.email());
        p.setActivo(r.activo() == null || r.activo());
        return proveedores.save(p);
    }
}
