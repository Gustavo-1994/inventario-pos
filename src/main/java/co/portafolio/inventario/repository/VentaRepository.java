package co.portafolio.inventario.repository;

import co.portafolio.inventario.domain.Venta;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @EntityGraph(attributePaths = {"caja", "cajero", "anuladaPor", "detalles", "detalles.producto"})
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> conDetalle(@Param("id") Long id);

    @EntityGraph(attributePaths = {"cajero"})
    @Query("select v from Venta v where v.fecha >= :desde and v.fecha < :hasta "
            + "and (:cajeroId is null or v.cajero.id = :cajeroId) order by v.fecha desc")
    List<Venta> listar(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
            @Param("cajeroId") Long cajeroId);

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.caja.id = :cajaId "
            + "and v.estado = co.portafolio.inventario.domain.EstadoVenta.COMPLETADA "
            + "and v.metodoPago = co.portafolio.inventario.domain.MetodoPago.EFECTIVO")
    BigDecimal totalEfectivo(@Param("cajaId") Long cajaId);

    @Query("select v.metodoPago, count(v), coalesce(sum(v.total), 0) from Venta v where v.caja.id = :cajaId "
            + "and v.estado = co.portafolio.inventario.domain.EstadoVenta.COMPLETADA group by v.metodoPago")
    List<Object[]> totalesPorMetodo(@Param("cajaId") Long cajaId);

    @Query("select count(v) from Venta v where v.caja.id = :cajaId "
            + "and v.estado = co.portafolio.inventario.domain.EstadoVenta.ANULADA")
    long anuladasEnCaja(@Param("cajaId") Long cajaId);
}
