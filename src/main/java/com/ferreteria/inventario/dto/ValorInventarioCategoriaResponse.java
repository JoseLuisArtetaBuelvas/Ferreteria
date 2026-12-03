package com.ferreteria.inventario.dto;

import java.math.BigDecimal;

public record ValorInventarioCategoriaResponse(
        Long categoriaId,
        String categoriaNombre,
        BigDecimal valorTotal,
        Long totalProductos
) {
}
