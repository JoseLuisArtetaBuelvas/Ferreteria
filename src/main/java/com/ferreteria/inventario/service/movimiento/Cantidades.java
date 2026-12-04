package com.ferreteria.inventario.service.movimiento;

import java.math.BigDecimal;

/**
 * Utilidades para mostrar cantidades en los mensajes de error.
 */
final class Cantidades {

    private Cantidades() {
    }

    /** 5.00 -> "5", 2.50 -> "2.5". */
    static String formatear(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString();
    }
}
