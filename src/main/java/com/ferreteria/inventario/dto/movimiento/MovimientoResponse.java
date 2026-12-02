package com.ferreteria.inventario.dto.movimiento;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ferreteria.inventario.entity.TipoMovimiento;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Movimiento registrado. {@code alerta} solo aparece al registrar un movimiento que deja
 * el producto con stock bajo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MovimientoResponse(
        Long id,
        Long productoId,
        String productoCodigo,
        String productoNombre,
        TipoMovimiento tipo,
        BigDecimal cantidad,
        BigDecimal costoUnitario,
        BigDecimal stockAnterior,
        BigDecimal stockResultante,
        BigDecimal costoPromedioResultante,
        String motivo,
        String referencia,
        LocalDateTime fecha,
        String alerta) {
}
