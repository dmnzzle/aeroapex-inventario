package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.Categoria;
import java.math.BigDecimal;
import java.util.List;

public record ReporteInventarioResponse(
        int productosActivos,
        long unidades,
        BigDecimal valorCosto,
        BigDecimal valorVenta,
        List<PorCategoria> porCategoria,
        List<ProductoResponse> stockBajo
) {

    public record PorCategoria(Categoria categoria, int productos, long unidades,
                               BigDecimal valorCosto, BigDecimal valorVenta) {
    }
}
