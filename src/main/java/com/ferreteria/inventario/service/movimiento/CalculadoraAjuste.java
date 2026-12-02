package com.ferreteria.inventario.service.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Ajuste por conteo físico: el stock pasa a ser la cantidad contada en la bodega.
 * Corrige pérdidas, daños o errores de registro. El costo promedio no cambia.
 */
@Component
public class CalculadoraAjuste implements CalculadoraMovimiento {

    @Override
    public TipoMovimiento tipo() {
        return TipoMovimiento.AJUSTE;
    }

    @Override
    public SaldoInventario calcular(SaldoInventario actual, BigDecimal cantidadContada, BigDecimal costoUnitario) {
        if (cantidadContada.compareTo(actual.stock()) == 0) {
            throw new ReglaNegocioException("La cantidad contada es igual al stock actual ("
                    + Cantidades.formatear(actual.stock()) + "); no hay nada que ajustar");
        }
        return new SaldoInventario(cantidadContada, actual.costoPromedio());
    }
}
