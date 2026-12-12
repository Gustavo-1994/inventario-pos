package co.portafolio.inventario.web;

import co.portafolio.inventario.service.CatalogoService;
import co.portafolio.inventario.service.ProductoService;
import co.portafolio.inventario.web.dto.ProductoDtos.AlertasResponse;
import co.portafolio.inventario.web.dto.ProductoDtos.CategoriaRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.CategoriaResponse;
import co.portafolio.inventario.web.dto.ProductoDtos.ProductoRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.ProductoResponse;
import co.portafolio.inventario.web.dto.ProductoDtos.ProveedorRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.ProveedorResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Catálogo")
public class CatalogoController {

    private final CatalogoService catalogo;
    private final ProductoService productos;

    public CatalogoController(CatalogoService catalogo, ProductoService productos) {
        this.catalogo = catalogo;
        this.productos = productos;
    }

    @GetMapping("/categorias")
    public List<CategoriaResponse> categorias() {
        return catalogo.categorias().stream().map(CategoriaResponse::de).toList();
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaResponse crearCategoria(@Valid @RequestBody CategoriaRequest r) {
        return CategoriaResponse.de(catalogo.crearCategoria(r));
    }

    @PutMapping("/categorias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaResponse renombrarCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaRequest r) {
        return CategoriaResponse.de(catalogo.renombrarCategoria(id, r));
    }

    @GetMapping("/proveedores")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProveedorResponse> proveedores() {
        return catalogo.proveedores().stream().map(ProveedorResponse::de).toList();
    }

    @PostMapping("/proveedores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorResponse crearProveedor(@Valid @RequestBody ProveedorRequest r) {
        return ProveedorResponse.de(catalogo.guardarProveedor(null, r));
    }

    @PutMapping("/proveedores/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorResponse actualizarProveedor(@PathVariable Long id, @Valid @RequestBody ProveedorRequest r) {
        return ProveedorResponse.de(catalogo.guardarProveedor(id, r));
    }

    @GetMapping("/productos")
    public List<ProductoResponse> productos(@RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(defaultValue = "false") boolean soloActivos) {
        return productos.buscar(q, categoriaId, soloActivos);
    }

    @GetMapping("/productos/{id}")
    public ProductoResponse producto(@PathVariable Long id) {
        return productos.obtener(id);
    }

    @GetMapping("/productos/codigo/{codigo}")
    public ProductoResponse porCodigo(@PathVariable String codigo) {
        return productos.porCodigo(codigo);
    }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoResponse crearProducto(@Valid @RequestBody ProductoRequest r) {
        return productos.crear(r);
    }

    @PutMapping("/productos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoResponse actualizarProducto(@PathVariable Long id, @Valid @RequestBody ProductoRequest r) {
        return productos.actualizar(id, r);
    }

    @GetMapping("/alertas")
    public AlertasResponse alertas() {
        return productos.alertas();
    }
}
