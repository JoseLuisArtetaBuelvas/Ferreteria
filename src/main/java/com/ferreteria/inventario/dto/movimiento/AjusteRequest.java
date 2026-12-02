package com.ferreteria.inventario.dto.movimiento;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Schema(description = "Ajuste por conteo físico: el stock queda en la cantidad contada")
public record AjusteRequest(
        @Schema(example = "1")
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El id del producto debe ser positivo")
        Long productoId,

        @Schema(example = "6")
        @NotNull(message = "La cantidad contada es obligatoria")
        @PositiveOrZero(message = "La cantidad contada no puede ser negativa")
        @Digits(integer = 10, fraction = 2, message = "La cantidad contada admite máximo 2 decimales")
        BigDecimal cantidadContada,

        @Schema(example = "Conteo mensual: una unidad dañada")
        @NotBlank(message = "El motivo es obligatorio en un ajuste")
        @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
        String motivo) {
}
