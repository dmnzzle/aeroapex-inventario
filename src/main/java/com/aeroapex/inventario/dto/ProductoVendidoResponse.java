package com.aeroapex.inventario.dto;

import java.math.BigDecimal;

public record ProductoVendidoResponse(
        Long productoId,
        String sku,
        String nombre,
        long unidades,
        BigDecimal ingresos
) {
}
