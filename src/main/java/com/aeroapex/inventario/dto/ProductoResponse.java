package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.entity.Producto;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductoResponse(
        Long id,
        String sku,
        String nombre,
        String descripcion,
        String marca,
        Categoria categoria,
        BigDecimal precioCosto,
        BigDecimal precioVenta,
        int existencias,
        int stockMinimo,
        boolean stockBajo,
        boolean activo,
        LocalDateTime actualizadoEn
) {

    public static ProductoResponse desde(Producto p) {
        return new ProductoResponse(p.getId(), p.getSku(), p.getNombre(), p.getDescripcion(), p.getMarca(),
                p.getCategoria(), p.getPrecioCosto(), p.getPrecioVenta(), p.getExistencias(), p.getStockMinimo(),
                p.tieneStockBajo(), p.isActivo(), p.getActualizadoEn());
    }
}
