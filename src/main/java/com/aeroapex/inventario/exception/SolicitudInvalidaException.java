package com.aeroapex.inventario.exception;

/** Los datos enviados no tienen sentido para la operación. Se responde con HTTP 400. */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
