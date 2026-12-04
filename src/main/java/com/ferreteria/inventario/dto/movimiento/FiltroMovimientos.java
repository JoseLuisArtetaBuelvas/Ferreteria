package com.ferreteria.inventario.dto.movimiento;

import com.ferreteria.inventario.entity.TipoMovimiento;
import java.time.LocalDate;

/**
 * Filtros opcionales para consultar movimientos. Un campo nulo no filtra.
 *
 * @param productoId solo los movimientos de este producto
 * @param tipo       ENTRADA, SALIDA o AJUSTE
 * @param desde      fecha inicial, incluida
 * @param hasta      fecha final, incluida
 */
public record FiltroMovimientos(Long productoId, TipoMovimiento tipo, LocalDate desde, LocalDate hasta) {
}
