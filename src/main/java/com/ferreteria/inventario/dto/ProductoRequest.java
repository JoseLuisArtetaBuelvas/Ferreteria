package com.ferreteria.inventario.dto;

import com.ferreteria.inventario.entity.UnidadMedida;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Datos para crear o actualizar un producto.
 *
 * <p>No incluye el stock ni el costo promedio: esos valores solo los modifica el
 * módulo de movimientos de inventario, para que el kardex explique siempre el saldo.</p>
 */
public record ProductoRequest(
        @NotBlank(message = "El código del producto es obligatorio")
        @Size(max = 30, message = "El código no puede superar los 30 caracteres")
        String codigo,

        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
        String descripcion,

        @NotNull(message = "La unidad de medida es obligatoria")
        UnidadMedida unidadMedida,

        @NotNull(message = "El precio de venta es obligatorio")
        @Positive(message = "El precio de venta debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El precio de venta admite máximo 10 enteros y 2 decimales")
        BigDecimal precioVenta,

        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El stock mínimo admite máximo 10 enteros y 2 decimales")
        BigDecimal stockMinimo,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        Long proveedorId,

        Boolean activo
) {
}
