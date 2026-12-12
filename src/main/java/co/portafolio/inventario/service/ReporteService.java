package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.CalculosVenta;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.ReporteRepository;
import co.portafolio.inventario.web.dto.ReporteDtos.MargenCategoria;
import co.portafolio.inventario.web.dto.ReporteDtos.ProductoVendido;
import co.portafolio.inventario.web.dto.ReporteDtos.ResumenVentas;
import co.portafolio.inventario.web.dto.ReporteDtos.Tablero;
import co.portafolio.inventario.web.dto.ReporteDtos.VentasPeriodo;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteService {

    private final ReporteRepository reportes;

    public ReporteService(ReporteRepository reportes) {
        this.reportes = reportes;
    }

    @Transactional(readOnly = true)
    public Tablero tablero(LocalDate desde, LocalDate hasta, int limite) {
        validar(desde, hasta);
        ResumenVentas resumen = reportes.resumen(desde, hasta);
        return new Tablero(resumen, CalculosVenta.margenPorcentaje(resumen.total(), resumen.costo()),
                reportes.ventasPorDia(desde, hasta), reportes.masVendidos(desde, hasta, limite),
                reportes.menosVendidos(desde, hasta, limite), reportes.margenPorCategoria(desde, hasta));
    }

    @Transactional(readOnly = true)
    public List<VentasPeriodo> porDia(LocalDate desde, LocalDate hasta) {
        validar(desde, hasta);
        return reportes.ventasPorDia(desde, hasta);
    }

    @Transactional(readOnly = true)
    public List<VentasPeriodo> porMes(int anio) {
        return reportes.ventasPorMes(anio);
    }

    @Transactional(readOnly = true)
    public List<ProductoVendido> masVendidos(LocalDate desde, LocalDate hasta, int limite) {
        validar(desde, hasta);
        return reportes.masVendidos(desde, hasta, limite);
    }

    @Transactional(readOnly = true)
    public List<ProductoVendido> menosVendidos(LocalDate desde, LocalDate hasta, int limite) {
        validar(desde, hasta);
        return reportes.menosVendidos(desde, hasta, limite);
    }

    @Transactional(readOnly = true)
    public List<MargenCategoria> margenPorCategoria(LocalDate desde, LocalDate hasta) {
        validar(desde, hasta);
        return reportes.margenPorCategoria(desde, hasta);
    }

    private static void validar(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("RANGO_INVALIDO", "La fecha final es anterior a la inicial");
        }
    }
}
