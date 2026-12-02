package com.ferreteria.inventario.service.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * Entrada de mercancía: suma la cantidad al stock y recalcula el costo promedio ponderado.
 *
 * <pre>
 * nuevo costo promedio = (stock actual x costo promedio actual + cantidad x costo unitario)
 *                        / (stock actual + cantidad)
 * </pre>
 *
 * <p>Ejemplo: hay 10 martillos a $20.000 y llegan 5 a $23.000.
 * (10 x 20.000 + 5 x 23.000) / 15 = $21.000 por martillo.</p>
 */
@Component
public class CalculadoraEntrada implements CalculadoraMovimiento {

    private static final int ESCALA_COSTO = 2;

    @Override
    public TipoMovimiento tipo() {
        return TipoMovimiento.ENTRADA;
    }

    @Override
    public SaldoInventario calcular(SaldoInventario actual, BigDecimal cantidad, BigDecimal costoUnitario) {
        if (costoUnitario == null || costoUnitario.signum() <= 0) {
            throw new ReglaNegocioException("Una entrada requiere un costo unitario mayor que cero");
        }
        BigDecimal nuevoStock = actual.stock().add(cantidad);
        BigDecimal valorEntrada = cantidad.multiply(costoUnitario);
        BigDecimal nuevoCostoPromedio = actual.valor()
                .add(valorEntrada)
                .divide(nuevoStock, ESCALA_COSTO, RoundingMode.HALF_UP);
        return new SaldoInventario(nuevoStock, nuevoCostoPromedio);
    }
}
