package com.aeroapex.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.aeroapex.inventario.dto.ReporteInventarioResponse;
import com.aeroapex.inventario.dto.ReporteVentasResponse;
import com.aeroapex.inventario.dto.VentasPorDiaResponse;
import com.aeroapex.inventario.entity.MetodoPago;
import com.aeroapex.inventario.entity.Venta;
import com.aeroapex.inventario.exception.SolicitudInvalidaException;
import com.aeroapex.inventario.repository.ProductoRepository;
import com.aeroapex.inventario.repository.VentaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReporteServiceTest {

    private static final LocalDate PRIMERO = LocalDate.of(2026, 3, 1);
    private static final LocalDate HOY = LocalDate.of(2026, 3, 15);

    private final VentaRepository ventas = mock(VentaRepository.class);
    private final ProductoRepository productos = mock(ProductoRepository.class);
    private final ReporteService servicio = new ReporteService(ventas, productos, DatosPrueba.RELOJ);

    @Test
    void resumeElMesEnCursoCuandoNoSeIndicanFechas() {
        LocalDateTime inicio = PRIMERO.atStartOfDay();
        LocalDateTime fin = HOY.plusDays(1).atStartOfDay();
        when(ventas.totalesPorDia(inicio, fin)).thenReturn(List.of(
                new VentasPorDiaResponse(PRIMERO, 2, new BigDecimal("300000")),
                new VentasPorDiaResponse(HOY, 1, new BigDecimal("100000"))));
        when(ventas.costoVendido(inicio, fin)).thenReturn(Optional.of(new BigDecimal("250000")));

        ReporteVentasResponse reporte = servicio.ventas(null, null);

        assertThat(reporte.numeroVentas()).isEqualTo(3);
        assertThat(reporte.ingresos()).isEqualByComparingTo("400000");
        assertThat(reporte.utilidadBruta()).isEqualByComparingTo("150000");
        assertThat(reporte.ticketPromedio()).isEqualByComparingTo("133333.33");
    }

    @Test
    void unPeriodoSinVentasDevuelveCeros() {
        when(ventas.costoVendido(any(), any())).thenReturn(Optional.empty());

        ReporteVentasResponse reporte = servicio.ventas(PRIMERO, HOY);

        assertThat(reporte.numeroVentas()).isZero();
        assertThat(reporte.ingresos()).isEqualByComparingTo("0");
        assertThat(reporte.ticketPromedio()).isEqualByComparingTo("0");
    }

    @Test
    void rechazaUnRangoDeFechasInvertido() {
        assertThatThrownBy(() -> servicio.ventas(HOY, PRIMERO)).isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void valoraElInventarioYDetectaStockBajo() {
        when(productos.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(
                DatosPrueba.producto(1L, "Casco", 180_000, 269_000, 2),
                DatosPrueba.producto(2L, "Guantes", 38_000, 65_000, 10)));

        ReporteInventarioResponse reporte = servicio.inventario();

        assertThat(reporte.unidades()).isEqualTo(12);
        assertThat(reporte.valorCosto()).isEqualByComparingTo("740000");
        assertThat(reporte.valorVenta()).isEqualByComparingTo("1188000");
        assertThat(reporte.stockBajo()).hasSize(1);
        assertThat(reporte.stockBajo().get(0).nombre()).isEqualTo("Casco");
    }

    @Test
    void elCsvProtegeLosTextosQueParecenFormulas() {
        when(ventas.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaAscIdAsc(any(), any()))
                .thenReturn(List.of(new Venta(HOY.atTime(9, 30), "=1+1 \"x\"", MetodoPago.NEQUI)));

        assertThat(servicio.ventasCsv(PRIMERO, HOY))
                .contains("2026-03-15 09:30;\"'=1+1 \"\"x\"\"\";NEQUI;0\r\n");
    }
}
