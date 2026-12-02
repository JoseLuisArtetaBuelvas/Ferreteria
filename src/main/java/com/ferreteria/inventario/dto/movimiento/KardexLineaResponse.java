package com.ferreteria.inventario.dto.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Una fila del kardex. En un ajuste, la diferencia contra el stock anterior
 * aparece como entrada (sobrante) o como salida (faltante).
 *
 * @param entrada       unidades que entraron
 * @param salida        unidades que salieron
 * @param saldo         stock después del movimiento
 * @param costoUnitario costo de compra (solo en entradas)
 * @param costoPromedio costo promedio después del movimiento
 * @param valorSaldo    saldo x costo promedio
 */
public record KardexLineaResponse(
        Long movimientoId,
        LocalDateTime fecha,
        TipoMovimiento tipo,
        String referencia,
        String motivo,
        BigDecimal entrada,
        BigDecimal salida,
        BigDecimal saldo,
        BigDecimal costoUnitario,
        BigDecimal costoPromedio,
        BigDecimal valorSaldo) {
}
