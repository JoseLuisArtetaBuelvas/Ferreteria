package com.ferreteria.inventario.exception;

/**
 * La petición es válida en formato pero viola una regla del negocio
 * (stock insuficiente, categoría con productos, etc.). Responde 422.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
