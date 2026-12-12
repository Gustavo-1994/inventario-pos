package co.portafolio.inventario.repository;

import co.portafolio.inventario.web.dto.ReporteDtos.MargenCategoria;
import co.portafolio.inventario.web.dto.ReporteDtos.ProductoVendido;
import co.portafolio.inventario.web.dto.ReporteDtos.ResumenVentas;
import co.portafolio.inventario.web.dto.ReporteDtos.VentasPeriodo;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ReporteRepository {

    private static final RowMapper<VentasPeriodo> PERIODO = (rs, i) -> new VentasPeriodo(
            rs.getString(1), rs.getLong("numero_ventas"), rs.getBigDecimal("total"),
            rs.getBigDecimal("costo"), rs.getBigDecimal("ganancia"));

    private static final RowMapper<ProductoVendido> PRODUCTO = (rs, i) -> new ProductoVendido(
            rs.getLong("producto_id"), rs.getString("codigo_barras"), rs.getString("nombre"),
            rs.getLong("unidades"), rs.getBigDecimal("ingresos"), rs.getBigDecimal("ganancia"));

    private final JdbcTemplate jdbc;

    public ReporteRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<VentasPeriodo> ventasPorDia(LocalDate desde, LocalDate hasta) {
        return jdbc.query("CALL sp_ventas_por_dia(?, ?)", PERIODO, Date.valueOf(desde), Date.valueOf(hasta));
    }

    public List<VentasPeriodo> ventasPorMes(int anio) {
        return jdbc.query("CALL sp_ventas_por_mes(?)", PERIODO, anio);
    }

    public List<ProductoVendido> masVendidos(LocalDate desde, LocalDate hasta, int limite) {
        return jdbc.query("CALL sp_productos_mas_vendidos(?, ?, ?)", PRODUCTO,
                Date.valueOf(desde), Date.valueOf(hasta), limite);
    }

    public List<ProductoVendido> menosVendidos(LocalDate desde, LocalDate hasta, int limite) {
        return jdbc.query("CALL sp_productos_menos_vendidos(?, ?, ?)", PRODUCTO,
                Date.valueOf(desde), Date.valueOf(hasta), limite);
    }

    public List<MargenCategoria> margenPorCategoria(LocalDate desde, LocalDate hasta) {
        return jdbc.query("CALL sp_margen_por_categoria(?, ?)", (rs, i) -> new MargenCategoria(
                rs.getString("categoria"), rs.getBigDecimal("ingresos"), rs.getBigDecimal("costo"),
                rs.getBigDecimal("ganancia"), rs.getBigDecimal("margen_pct")),
                Date.valueOf(desde), Date.valueOf(hasta));
    }

    public ResumenVentas resumen(LocalDate desde, LocalDate hasta) {
        List<ResumenVentas> filas = jdbc.query("CALL sp_resumen_ventas(?, ?)", (rs, i) -> new ResumenVentas(
                rs.getLong("numero_ventas"), rs.getBigDecimal("total"), rs.getBigDecimal("costo"),
                rs.getBigDecimal("ganancia"), rs.getBigDecimal("ticket_promedio"), rs.getLong("anuladas")),
                Date.valueOf(desde), Date.valueOf(hasta));
        return filas.get(0);
    }
}
