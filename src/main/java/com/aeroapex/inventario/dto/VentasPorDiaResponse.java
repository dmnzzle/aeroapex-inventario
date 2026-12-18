package com.aeroapex.inventario.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VentasPorDiaResponse(LocalDate fecha, long ventas, BigDecimal total) {
}
