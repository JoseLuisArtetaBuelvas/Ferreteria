package com.ferreteria.inventario.exception;

/**
 * Ya existe un recurso con un valor que debe ser único (nombre, NIT, código). Responde 409.
 */
public class RecursoDuplicadoException extends RuntimeException {

    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
