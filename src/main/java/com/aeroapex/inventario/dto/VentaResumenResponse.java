package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.MetodoPago;
import com.aeroapex.inventario.entity.Venta;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VentaResumenResponse(
        Long id,
        LocalDateTime fecha,
        String cliente,
        MetodoPago metodoPago,
        BigDecimal total
) {

    public static VentaResumenResponse desde(Venta v) {
        return new VentaResumenResponse(v.getId(), v.getFecha(), v.getCliente(), v.getMetodoPago(), v.getTotal());
    }
}
