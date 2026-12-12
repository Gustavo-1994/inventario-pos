package co.portafolio.inventario.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class CalculosVenta {

    private CalculosVenta() {
    }

    public record Linea(int cantidad, BigDecimal precioUnitario, BigDecimal costoUnitario) {

        public Linea {
            if (cantidad <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
            }
            if (precioUnitario == null || precioUnitario.signum() < 0 || costoUnitario == null || costoUnitario.signum() < 0) {
                throw new IllegalArgumentException("Precio y costo deben ser cero o positivos");
            }
        }

        public BigDecimal subtotal() {
            return dinero(precioUnitario.multiply(BigDecimal.valueOf(cantidad)));
        }

        public BigDecimal costo() {
            return dinero(costoUnitario.multiply(BigDecimal.valueOf(cantidad)));
        }
    }

    public static BigDecimal total(List<Linea> lineas) {
        return lineas.stream().map(Linea::subtotal).reduce(cero(), BigDecimal::add);
    }

    public static BigDecimal costoTotal(List<Linea> lineas) {
        return lineas.stream().map(Linea::costo).reduce(cero(), BigDecimal::add);
    }

    public static BigDecimal ganancia(BigDecimal total, BigDecimal costo) {
        return dinero(total.subtract(costo));
    }

    public static BigDecimal margenPorcentaje(BigDecimal total, BigDecimal costo) {
        if (total.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return total.subtract(costo).multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }

    public static BigDecimal cambio(BigDecimal total, BigDecimal recibido) {
        if (recibido == null) {
            return cero();
        }
        if (recibido.compareTo(total) < 0) {
            throw new IllegalArgumentException("El monto recibido es menor que el total");
        }
        return dinero(recibido.subtract(total));
    }

    public static BigDecimal dinero(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal cero() {
        return BigDecimal.ZERO.setScale(2);
    }
}
