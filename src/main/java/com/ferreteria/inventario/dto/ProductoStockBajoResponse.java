package com.ferreteria.inventario.dto;

import java.math.BigDecimal;

public record ProductoStockBajoResponse(
        Long id,
        String codigo,
        String nombre,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        String categoriaNombre
) {
}
