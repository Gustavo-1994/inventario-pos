package co.portafolio.inventario.web;

import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.service.CajaService;
import co.portafolio.inventario.service.EntradaService;
import co.portafolio.inventario.service.VentaService;
import co.portafolio.inventario.web.dto.ProductoDtos.EntradaRequest;
import co.portafolio.inventario.web.dto.ProductoDtos.EntradaResponse;
import co.portafolio.inventario.web.dto.VentaDtos.AbrirCajaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.AnulacionRequest;
import co.portafolio.inventario.web.dto.VentaDtos.CajaResponse;
import co.portafolio.inventario.web.dto.VentaDtos.CerrarCajaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.ResumenCaja;
import co.portafolio.inventario.web.dto.VentaDtos.VentaRequest;
import co.portafolio.inventario.web.dto.VentaDtos.VentaResponse;
import co.portafolio.inventario.web.dto.VentaDtos.VentaResumenResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Operación")
public class OperacionController {

    private final VentaService ventas;
    private final CajaService cajas;
    private final EntradaService entradas;

    public OperacionController(VentaService ventas, CajaService cajas, EntradaService entradas) {
        this.ventas = ventas;
        this.cajas = cajas;
        this.entradas = entradas;
    }

    @PostMapping("/ventas")
    @ResponseStatus(HttpStatus.CREATED)
    public VentaResponse vender(@AuthenticationPrincipal UsuarioAutenticado u, @Valid @RequestBody VentaRequest r) {
        return VentaResponse.de(ventas.registrar(u, r));
    }

    @GetMapping("/ventas")
    public List<VentaResumenResponse> listarVentas(@AuthenticationPrincipal UsuarioAutenticado u,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ventas.listar(u, desde, hasta).stream().map(VentaResumenResponse::de).toList();
    }

    @GetMapping("/ventas/{id}")
    public VentaResponse venta(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        return VentaResponse.de(ventas.obtener(u, id));
    }

    @PostMapping("/ventas/{id}/anular")
    public VentaResponse anular(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody AnulacionRequest r) {
        return VentaResponse.de(ventas.anular(u, id, r.motivo()));
    }

    @PostMapping("/cajas/abrir")
    @ResponseStatus(HttpStatus.CREATED)
    public CajaResponse abrirCaja(@AuthenticationPrincipal UsuarioAutenticado u, @Valid @RequestBody AbrirCajaRequest r) {
        return CajaResponse.de(cajas.abrir(u, r.montoInicial()));
    }

    @GetMapping("/cajas/actual")
    public ResponseEntity<ResumenCaja> cajaActual(@AuthenticationPrincipal UsuarioAutenticado u) {
        return cajas.abiertaDe(u.id())
                .map(c -> ResponseEntity.ok(cajas.resumen(u, c.getId())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/cajas/{id}/cerrar")
    public CajaResponse cerrarCaja(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody CerrarCajaRequest r) {
        return CajaResponse.de(cajas.cerrar(u, id, r.montoContado()));
    }

    @GetMapping("/cajas/{id}/resumen")
    public ResumenCaja resumenCaja(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id) {
        return cajas.resumen(u, id);
    }

    @GetMapping("/cajas")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CajaResponse> cajas(@RequestParam(defaultValue = "50") int limite) {
        return cajas.recientes(limite).stream().map(CajaResponse::de).toList();
    }

    @PostMapping("/entradas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public List<EntradaResponse> registrarEntrada(@AuthenticationPrincipal UsuarioAutenticado u,
            @Valid @RequestBody EntradaRequest r) {
        return entradas.registrar(u, r).stream().map(EntradaResponse::de).toList();
    }

    @GetMapping("/entradas")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EntradaResponse> listarEntradas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return entradas.listar(desde, hasta).stream().map(EntradaResponse::de).toList();
    }
}
