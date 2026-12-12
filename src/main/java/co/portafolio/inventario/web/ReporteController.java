package co.portafolio.inventario.web;

import co.portafolio.inventario.service.ReporteService;
import co.portafolio.inventario.web.dto.ReporteDtos.MargenCategoria;
import co.portafolio.inventario.web.dto.ReporteDtos.ProductoVendido;
import co.portafolio.inventario.web.dto.ReporteDtos.Tablero;
import co.portafolio.inventario.web.dto.ReporteDtos.VentasPeriodo;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reportes")
public class ReporteController {

    private final ReporteService reportes;

    public ReporteController(ReporteService reportes) {
        this.reportes = reportes;
    }

    @GetMapping("/tablero")
    public Tablero tablero(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limite) {
        return reportes.tablero(desde, hasta, limite);
    }

    @GetMapping("/ventas-diarias")
    public List<VentasPeriodo> porDia(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reportes.porDia(desde, hasta);
    }

    @GetMapping("/ventas-mensuales")
    public List<VentasPeriodo> porMes(@RequestParam @Min(2000) @Max(2100) int anio) {
        return reportes.porMes(anio);
    }

    @GetMapping("/mas-vendidos")
    public List<ProductoVendido> masVendidos(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limite) {
        return reportes.masVendidos(desde, hasta, limite);
    }

    @GetMapping("/menos-vendidos")
    public List<ProductoVendido> menosVendidos(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limite) {
        return reportes.menosVendidos(desde, hasta, limite);
    }

    @GetMapping("/margen-categorias")
    public List<MargenCategoria> margen(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reportes.margenPorCategoria(desde, hasta);
    }
}
