package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.DetalleVenta;
import com.aeroapex.inventario.entity.MetodoPago;
import com.aeroapex.inventario.entity.Venta;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VentaResponse(
        Long id,
        LocalDateTime fecha,
        String cliente,
        MetodoPago metodoPago,
        List<Detalle> detalles,
        BigDecimal total
) {

    public record Detalle(Long productoId, String sku, String nombre, int cantidad,
                          BigDecimal precioUnitario, BigDecimal subtotal) {

        static Detalle desde(DetalleVenta d) {
            return new Detalle(d.getProducto().getId(), d.getProducto().getSku(), d.getProducto().getNombre(),
                    d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal());
        }
    }

    public static VentaResponse desde(Venta v) {
        return new VentaResponse(v.getId(), v.getFecha(), v.getCliente(), v.getMetodoPago(),
                v.getDetalles().stream().map(Detalle::desde).toList(), v.getTotal());
    }
}
