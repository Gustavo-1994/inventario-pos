package co.portafolio.inventario.repository;

import co.portafolio.inventario.domain.EntradaInventario;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntradaInventarioRepository extends JpaRepository<EntradaInventario, Long> {

    @EntityGraph(attributePaths = {"producto", "proveedor", "usuario"})
    List<EntradaInventario> findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(
            LocalDateTime desde, LocalDateTime hasta);
}
