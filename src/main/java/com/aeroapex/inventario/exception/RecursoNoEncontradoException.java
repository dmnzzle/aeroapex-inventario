package com.aeroapex.inventario.exception;

public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, Long id) {
        super("No existe %s con id %d".formatted(recurso, id));
    }
}
