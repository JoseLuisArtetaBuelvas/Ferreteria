package com.ferreteria.inventario.service.movimiento;

import java.math.BigDecimal;

/**
 * Estado del inventario de un producto en un momento dado: cuántas unidades hay
 * y cuánto costó, en promedio, cada una.
 *
 * @param stock         unidades disponibles
 * @param costoPromedio costo promedio ponderado por unidad
 */
public record SaldoInventario(BigDecimal stock, BigDecimal costoPromedio) {

    /** Valor del inventario: stock x costo promedio. */
    public BigDecimal valor() {
        return stock.multiply(costoPromedio);
    }
}
