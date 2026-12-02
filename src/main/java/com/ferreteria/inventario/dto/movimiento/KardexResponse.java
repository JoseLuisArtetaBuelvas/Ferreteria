package com.ferreteria.inventario.dto.movimiento;

import com.ferreteria.inventario.entity.UnidadMedida;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Kardex de un producto: su saldo actual y la historia de movimientos que lo explica,
 * del más antiguo al más reciente.
 */
public record KardexResponse(
        Long productoId,
        String codigo,
        String nombre,
        UnidadMedida unidadMedida,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        boolean stockBajo,
        BigDecimal costoPromedio,
        BigDecimal valorInventario,
        LocalDate desde,
        LocalDate hasta,
        BigDecimal totalEntradas,
        BigDecimal totalSalidas,
        List<KardexLineaResponse> movimientos) {
}
