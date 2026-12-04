package com.ferreteria.inventario.service.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import java.math.BigDecimal;

/**
 * Calcula cómo queda el saldo de un producto después de un tipo de movimiento.
 *
 * <p>Es el patrón Strategy: hay una implementación por cada {@link TipoMovimiento}
 * y el servicio elige la que corresponde. Para agregar un tipo nuevo (por ejemplo,
 * una devolución) se crea otra clase sin modificar las existentes (principio abierto/cerrado).</p>
 *
 * <p>Las implementaciones son funciones puras: no tocan la base de datos, solo hacen cuentas
 * y validan reglas. Por eso se prueban sin Spring ni mocks.</p>
 */
public interface CalculadoraMovimiento {

    /** Tipo de movimiento que resuelve esta calculadora. */
    TipoMovimiento tipo();

    /**
     * @param actual        saldo antes del movimiento
     * @param cantidad      unidades movidas (en un ajuste, la cantidad contada)
     * @param costoUnitario costo de compra por unidad; solo se usa en las entradas
     * @return saldo después del movimiento
     */
    SaldoInventario calcular(SaldoInventario actual, BigDecimal cantidad, BigDecimal costoUnitario);
}
