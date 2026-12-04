package com.ferreteria.inventario.dto.movimiento;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Schema(description = "Venta o despacho de mercancía")
public record SalidaRequest(
        @Schema(example = "1")
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El id del producto debe ser positivo")
        Long productoId,

        @Schema(example = "3")
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "La cantidad admite máximo 2 decimales")
        BigDecimal cantidad,

        @Schema(example = "VEN-5531")
        @Size(max = 50, message = "La referencia admite máximo 50 caracteres")
        String referencia,

        @Schema(example = "Venta de mostrador")
        @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
        String motivo) {
}
