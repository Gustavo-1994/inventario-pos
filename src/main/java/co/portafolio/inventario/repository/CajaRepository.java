package co.portafolio.inventario.repository;

import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.EstadoCaja;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CajaRepository extends JpaRepository<Caja, Long> {

    @EntityGraph(attributePaths = {"cajero", "cerradaPor"})
    Optional<Caja> findFirstByCajeroIdAndEstado(Long cajeroId, EstadoCaja estado);

    boolean existsByCajeroIdAndEstado(Long cajeroId, EstadoCaja estado);

    @EntityGraph(attributePaths = {"cajero", "cerradaPor"})
    @Query("select c from Caja c order by c.abiertaEn desc")
    List<Caja> recientes(Pageable pagina);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Caja c where c.id = :id")
    Optional<Caja> bloquear(@Param("id") Long id);
}
