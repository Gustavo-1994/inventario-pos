package co.portafolio.inventario.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CuadreCaja {

    private CuadreCaja() {
    }

    public static BigDecimal esperado(BigDecimal montoInicial, BigDecimal ventasEfectivo) {
        return montoInicial.add(ventasEfectivo).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal diferencia(BigDecimal contado, BigDecimal esperado) {
        return contado.subtract(esperado).setScale(2, RoundingMode.HALF_UP);
    }

    public static boolean puedeCerrar(Long usuarioQueCierra, Long cajeroQueAbrio, boolean esAdmin) {
        return esAdmin || cajeroQueAbrio.equals(usuarioQueCierra);
    }
}
