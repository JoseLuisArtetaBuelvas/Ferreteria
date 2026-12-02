package com.ferreteria.inventario.exception;

/**
 * El recurso pedido no existe. Responde 404.
 *
 * <p>Uso: {@code throw RecursoNoEncontradoException.porId("Producto", id);}</p>
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

    public static RecursoNoEncontradoException porId(String recurso, Object id) {
        return new RecursoNoEncontradoException(recurso + " con id " + id + " no existe");
    }
}
