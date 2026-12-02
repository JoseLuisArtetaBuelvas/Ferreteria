package com.ferreteria.inventario.service.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Salida de mercancía (venta o despacho): resta la cantidad del stock.
 * El costo promedio no cambia, porque las unidades que salen valen lo mismo que las que quedan.
 * Nunca permite que el stock quede negativo.
 */
@Component
public class CalculadoraSalida implements CalculadoraMovimiento {

    @Override
    public TipoMovimiento tipo() {
        return TipoMovimiento.SALIDA;
    }

    @Override
    public SaldoInventario calcular(SaldoInventario actual, BigDecimal cantidad, BigDecimal costoUnitario) {
        if (cantidad.compareTo(actual.stock()) > 0) {
            throw new ReglaNegocioException("Stock insuficiente: disponible "
                    + Cantidades.formatear(actual.stock()) + ", solicitado " + Cantidades.formatear(cantidad));
        }
        return new SaldoInventario(actual.stock().subtract(cantidad), actual.costoPromedio());
    }
}
