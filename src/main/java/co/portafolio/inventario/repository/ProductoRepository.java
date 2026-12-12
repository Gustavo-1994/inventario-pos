package co.portafolio.inventario.repository;

import co.portafolio.inventario.domain.Producto;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @EntityGraph(attributePaths = "categoria")
    Optional<Producto> findByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarras(String codigoBarras);

    @EntityGraph(attributePaths = "categoria")
    @Query("select p from Producto p where "
            + "(:q is null or lower(p.nombre) like lower(concat('%', :q, '%')) or p.codigoBarras = :q) "
            + "and (:categoriaId is null or p.categoria.id = :categoriaId) "
            + "and (:soloActivos = false or p.activo = true) "
            + "order by p.nombre")
    List<Producto> buscar(@Param("q") String q, @Param("categoriaId") Long categoriaId,
            @Param("soloActivos") boolean soloActivos);

    @EntityGraph(attributePaths = "categoria")
    @Query("select p from Producto p where p.activo = true and p.stock <= p.stockMinimo order by p.stock, p.nombre")
    List<Producto> conStockBajo();

    @EntityGraph(attributePaths = "categoria")
    @Query("select p from Producto p where p.activo = true and p.stock > 0 and p.fechaVencimiento is not null "
            + "and p.fechaVencimiento <= :limite order by p.fechaVencimiento, p.nombre")
    List<Producto> conVencimientoHasta(@Param("limite") LocalDate limite);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids order by p.id")
    List<Producto> bloquear(@Param("ids") Collection<Long> ids);
}
