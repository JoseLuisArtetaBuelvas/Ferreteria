package com.ferreteria.inventario.mapper;

import com.ferreteria.inventario.dto.movimiento.KardexLineaResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Convierte entidades de movimiento en DTO de respuesta. La API nunca expone entidades.
 */
public final class MovimientoMapper {

    private MovimientoMapper() {
    }

    public static MovimientoResponse aRespuesta(MovimientoInventario movimiento) {
        return aRespuesta(movimiento, null);
    }

    public static MovimientoResponse aRespuesta(MovimientoInventario movimiento, String alerta) {
        Producto producto = movimiento.getProducto();
        return new MovimientoResponse(
                movimiento.getId(),
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                movimiento.getTipo(),
                movimiento.getCantidad(),
                movimiento.getCostoUnitario(),
                movimiento.getStockAnterior(),
                movimiento.getStockResultante(),
                movimiento.getCostoPromedioResultante(),
                movimiento.getMotivo(),
                movimiento.getReferencia(),
                movimiento.getFecha(),
                alerta);
    }

    /**
     * La entrada o salida se calcula con la diferencia de saldos, así un ajuste
     * se lee igual que una entrada (sobrante) o una salida (faltante).
     */
    public static KardexLineaResponse aLineaKardex(MovimientoInventario movimiento) {
        BigDecimal diferencia = movimiento.getStockResultante().subtract(movimiento.getStockAnterior());
        BigDecimal entrada = diferencia.signum() > 0 ? diferencia : BigDecimal.ZERO;
        BigDecimal salida = diferencia.signum() < 0 ? diferencia.negate() : BigDecimal.ZERO;
        return new KardexLineaResponse(
                movimiento.getId(),
                movimiento.getFecha(),
                movimiento.getTipo(),
                movimiento.getReferencia(),
                movimiento.getMotivo(),
                entrada,
                salida,
                movimiento.getStockResultante(),
                movimiento.getCostoUnitario(),
                movimiento.getCostoPromedioResultante(),
                valor(movimiento.getStockResultante(), movimiento.getCostoPromedioResultante()));
    }

    public static BigDecimal valor(BigDecimal cantidad, BigDecimal costo) {
        return cantidad.multiply(costo).setScale(2, RoundingMode.HALF_UP);
    }
}
