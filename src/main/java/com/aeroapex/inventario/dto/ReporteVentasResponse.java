package com.aeroapex.inventario.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReporteVentasResponse(
        LocalDate desde,
        LocalDate hasta,
        long numeroVentas,
        BigDecimal ingresos,
        BigDecimal costoVendido,
        BigDecimal utilidadBruta,
        BigDecimal ticketPromedio,
        List<VentasPorDiaResponse> porDia,
        List<VentasPorMetodoPagoResponse> porMetodoPago
) {
}
