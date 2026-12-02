package com.ferreteria.inventario.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo JSON que devuelve la API cuando una petición falla.
 *
 * @param fecha    momento del error
 * @param estado   código HTTP (404, 409, ...)
 * @param error    nombre del estado HTTP
 * @param mensaje  explicación para quien consume la API
 * @param ruta     endpoint que se llamó
 * @param detalles errores por campo (solo en validaciones)
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        LocalDateTime fecha,
        int estado,
        String error,
        String mensaje,
        String ruta,
        Map<String, String> detalles) {
}
