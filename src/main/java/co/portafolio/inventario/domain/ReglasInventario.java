package co.portafolio.inventario.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class ReglasInventario {

    private ReglasInventario() {
    }

    public static boolean stockBajo(int stock, int stockMinimo) {
        return stock <= stockMinimo;
    }

    public static boolean vencido(LocalDate vencimiento, LocalDate hoy) {
        return vencimiento != null && vencimiento.isBefore(hoy);
    }

    public static boolean porVencer(LocalDate vencimiento, LocalDate hoy, int dias) {
        return vencimiento != null && !vencimiento.isBefore(hoy) && !vencimiento.isAfter(hoy.plusDays(dias));
    }

    public static boolean hayStock(int stock, int solicitado) {
        return solicitado > 0 && stock >= solicitado;
    }

    public static BigDecimal costoPromedio(int stockActual, BigDecimal costoActual, int cantidadEntrada, BigDecimal costoEntrada) {
        if (cantidadEntrada <= 0) {
            throw new IllegalArgumentException("La cantidad de la entrada debe ser mayor que cero");
        }
        int base = Math.max(stockActual, 0);
        BigDecimal valorActual = costoActual.multiply(BigDecimal.valueOf(base));
        BigDecimal valorEntrada = costoEntrada.multiply(BigDecimal.valueOf(cantidadEntrada));
        return valorActual.add(valorEntrada).divide(BigDecimal.valueOf(base + cantidadEntrada), 2, RoundingMode.HALF_UP);
    }

    public static LocalDate vencimientoTrasEntrada(int stockActual, LocalDate actual, LocalDate entrada) {
        if (entrada == null) {
            return stockActual > 0 ? actual : null;
        }
        if (stockActual <= 0 || actual == null) {
            return entrada;
        }
        return actual.isBefore(entrada) ? actual : entrada;
    }
}
