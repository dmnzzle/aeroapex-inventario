package com.aeroapex.inventario.exception;

/** La solicitud es válida, pero incumple una regla del negocio. Se responde con HTTP 409. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
