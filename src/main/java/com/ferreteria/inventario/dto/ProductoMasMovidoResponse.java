package com.ferreteria.inventario.dto;

import java.math.BigDecimal;

public record ProductoMasMovidoResponse(
        Long productoId,
        String codigo,
        String nombre,
        Long totalMovimientos,
        BigDecimal cantidadTotalMovida
) {
}
