package com.aeroapex.inventario.exception;

public class StockInsuficienteException extends ReglaNegocioException {

    public StockInsuficienteException(String producto, int disponibles, int solicitadas) {
        super("Existencias insuficientes de '%s': disponibles %d, solicitadas %d"
                .formatted(producto, disponibles, solicitadas));
    }
}
