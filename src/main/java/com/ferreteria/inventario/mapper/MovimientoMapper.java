package com.ferreteria.inventario.mapper;

import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;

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
}
