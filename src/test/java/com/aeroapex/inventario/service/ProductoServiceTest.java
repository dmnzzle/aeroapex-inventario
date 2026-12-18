package com.aeroapex.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aeroapex.inventario.dto.ActualizarExistenciasRequest;
import com.aeroapex.inventario.dto.CrearProductoRequest;
import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.entity.MovimientoInventario;
import com.aeroapex.inventario.entity.Producto;
import com.aeroapex.inventario.entity.TipoMovimiento;
import com.aeroapex.inventario.exception.ReglaNegocioException;
import com.aeroapex.inventario.exception.SolicitudInvalidaException;
import com.aeroapex.inventario.exception.StockInsuficienteException;
import com.aeroapex.inventario.repository.MovimientoInventarioRepository;
import com.aeroapex.inventario.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ProductoServiceTest {

    private final ProductoRepository productos = mock(ProductoRepository.class);
    private final MovimientoInventarioRepository movimientos = mock(MovimientoInventarioRepository.class);
    private final ProductoService servicio =
            new ProductoService(productos, movimientos, DatosPrueba.RELOJ);

    private final Producto casco = DatosPrueba.producto(1L, "Casco", 180_000, 269_000, 5);

    @BeforeEach
    void prepararRepositorios() {
        when(productos.buscarParaActualizar(1L)).thenReturn(Optional.of(casco));
        when(productos.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    void normalizaElSkuAlCrear() {
        assertThat(servicio.crear(nuevo(" cha-001 ")).sku()).isEqualTo("CHA-001");
    }

    @Test
    void rechazaUnSkuRepetido() {
        when(productos.existsBySku("CHA-001")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(nuevo("cha-001"))).isInstanceOf(ReglaNegocioException.class);
        verify(productos, never()).save(any());
    }

    @Test
    void laEntradaSumaYQuedaRegistrada() {
        cambiar(TipoMovimiento.ENTRADA, 10);

        ArgumentCaptor<MovimientoInventario> registro = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientos).save(registro.capture());
        assertThat(casco.getExistencias()).isEqualTo(15);
        assertThat(registro.getValue().getExistenciaAnterior()).isEqualTo(5);
        assertThat(registro.getValue().getExistenciaNueva()).isEqualTo(15);
    }

    @Test
    void laSalidaNoPuedeDejarExistenciasNegativas() {
        assertThatThrownBy(() -> cambiar(TipoMovimiento.SALIDA, 6)).isInstanceOf(StockInsuficienteException.class);
        assertThat(casco.getExistencias()).isEqualTo(5);
    }

    @Test
    void elAjusteFijaLaCantidadContadaIncluidoCero() {
        cambiar(TipoMovimiento.AJUSTE, 0);

        assertThat(casco.getExistencias()).isZero();
    }

    @Test
    void noPermiteRegistrarVentasComoMovimientoManual() {
        assertThatThrownBy(() -> cambiar(TipoMovimiento.VENTA, 1)).isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void rechazaEntradasDeCeroUnidades() {
        assertThatThrownBy(() -> cambiar(TipoMovimiento.ENTRADA, 0)).isInstanceOf(SolicitudInvalidaException.class);
    }

    private void cambiar(TipoMovimiento tipo, int cantidad) {
        servicio.actualizarExistencias(1L, new ActualizarExistenciasRequest(tipo, cantidad, "Prueba"));
    }

    private static CrearProductoRequest nuevo(String sku) {
        return new CrearProductoRequest(sku, "Chaqueta", null, null, Categoria.PROTECCION,
                new BigDecimal("95000"), new BigDecimal("159000"), 10, 3);
    }
}
