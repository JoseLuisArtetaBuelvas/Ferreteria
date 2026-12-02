package com.ferreteria.inventario.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Respuesta paginada estable para cualquier listado de la API.
 * Uso: {@code PaginaResponse.de(pagina)}.
 */
public record PaginaResponse<T>(
        List<T> contenido,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas,
        boolean primera,
        boolean ultima) {

    public static <T> PaginaResponse<T> de(Page<T> pagina) {
        return new PaginaResponse<>(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages(),
                pagina.isFirst(),
                pagina.isLast());
    }
}
