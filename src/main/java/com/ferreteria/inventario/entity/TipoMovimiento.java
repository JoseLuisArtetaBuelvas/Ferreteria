package com.ferreteria.inventario.entity;

/**
 * Tipo de movimiento de inventario.
 * <ul>
 *   <li>ENTRADA: compra o recepción de mercancía; suma al stock y recalcula el costo promedio.</li>
 *   <li>SALIDA: venta o despacho; resta del stock.</li>
 *   <li>AJUSTE: conteo físico; deja el stock en la cantidad contada.</li>
 * </ul>
 */
public enum TipoMovimiento {
    ENTRADA,
    SALIDA,
    AJUSTE
}
