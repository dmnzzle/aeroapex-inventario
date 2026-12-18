package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.MetodoPago;
import java.math.BigDecimal;

public record VentasPorMetodoPagoResponse(MetodoPago metodoPago, long ventas, BigDecimal total) {
}
