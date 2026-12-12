package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.Caja;
import co.portafolio.inventario.domain.CuadreCaja;
import co.portafolio.inventario.domain.EstadoCaja;
import co.portafolio.inventario.domain.MetodoPago;
import co.portafolio.inventario.exception.ConflictoException;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.CajaRepository;
import co.portafolio.inventario.repository.VentaRepository;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.web.dto.VentaDtos.CajaResponse;
import co.portafolio.inventario.web.dto.VentaDtos.ResumenCaja;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CajaService {

    private final CajaRepository cajas;
    private final VentaRepository ventas;
    private final UsuarioService usuarios;
    private final Clock reloj;

    public CajaService(CajaRepository cajas, VentaRepository ventas, UsuarioService usuarios, Clock reloj) {
        this.cajas = cajas;
        this.ventas = ventas;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional
    public Caja abrir(UsuarioAutenticado actor, BigDecimal montoInicial) {
        if (cajas.existsByCajeroIdAndEstado(actor.id(), EstadoCaja.ABIERTA)) {
            throw new ConflictoException("CAJA_YA_ABIERTA", "Ya tiene una caja abierta");
        }
        Caja c = new Caja();
        c.setCajero(usuarios.obtener(actor.id()));
        c.setEstado(EstadoCaja.ABIERTA);
        c.setAbiertaEn(LocalDateTime.now(reloj));
        c.setMontoInicial(montoInicial.setScale(2, RoundingMode.HALF_UP));
        return cajas.save(c);
    }

    @Transactional(readOnly = true)
    public Optional<Caja> abiertaDe(Long usuarioId) {
        return cajas.findFirstByCajeroIdAndEstado(usuarioId, EstadoCaja.ABIERTA);
    }

    @Transactional
    public Caja cerrar(UsuarioAutenticado actor, Long cajaId, BigDecimal montoContado) {
        Caja c = cajas.bloquear(cajaId).orElseThrow(() -> new NoEncontradoException("Caja no encontrada"));
        if (c.getEstado() != EstadoCaja.ABIERTA) {
            throw new ReglaNegocioException("CAJA_CERRADA", "La caja ya está cerrada");
        }
        if (!CuadreCaja.puedeCerrar(actor.id(), c.getCajero().getId(), actor.esAdmin())) {
            throw new AccessDeniedException("Solo el cajero que abrió la caja o un administrador pueden cerrarla");
        }
        BigDecimal esperado = CuadreCaja.esperado(c.getMontoInicial(), ventas.totalEfectivo(c.getId()));
        BigDecimal contado = montoContado.setScale(2, RoundingMode.HALF_UP);
        c.setMontoEsperado(esperado);
        c.setMontoContado(contado);
        c.setDiferencia(CuadreCaja.diferencia(contado, esperado));
        c.setEstado(EstadoCaja.CERRADA);
        c.setCerradaEn(LocalDateTime.now(reloj));
        c.setCerradaPor(usuarios.obtener(actor.id()));
        return c;
    }

    @Transactional(readOnly = true)
    public ResumenCaja resumen(UsuarioAutenticado actor, Long cajaId) {
        Caja c = cajas.findById(cajaId).orElseThrow(() -> new NoEncontradoException("Caja no encontrada"));
        if (!actor.esAdmin() && !c.getCajero().getId().equals(actor.id())) {
            throw new AccessDeniedException("La caja pertenece a otro cajero");
        }
        Map<MetodoPago, BigDecimal> totales = new EnumMap<>(MetodoPago.class);
        Map<MetodoPago, Long> conteos = new EnumMap<>(MetodoPago.class);
        for (MetodoPago m : MetodoPago.values()) {
            totales.put(m, BigDecimal.ZERO.setScale(2));
            conteos.put(m, 0L);
        }
        for (Object[] fila : ventas.totalesPorMetodo(cajaId)) {
            MetodoPago m = (MetodoPago) fila[0];
            conteos.put(m, ((Number) fila[1]).longValue());
            totales.put(m, new BigDecimal(fila[2].toString()).setScale(2, RoundingMode.HALF_UP));
        }
        BigDecimal esperado = CuadreCaja.esperado(c.getMontoInicial(), totales.get(MetodoPago.EFECTIVO));
        return new ResumenCaja(CajaResponse.de(c), esperado, totales, conteos, ventas.anuladasEnCaja(cajaId));
    }

    @Transactional(readOnly = true)
    public List<Caja> recientes(int limite) {
        return cajas.recientes(PageRequest.of(0, Math.min(Math.max(limite, 1), 200)));
    }
}
