package com.aeroapex.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aeroapex.inventario.dto.RegistrarVentaRequest;
import com.aeroapex.inventario.dto.RegistrarVentaRequest.Item;
import com.aeroapex.inventario.dto.VentaResponse;
import com.aeroapex.inventario.entity.MetodoPago;
import com.aeroapex.inventario.entity.Producto;
import com.aeroapex.inventario.exception.RecursoNoEncontradoException;
import com.aeroapex.inventario.exception.ReglaNegocioException;
import com.aeroapex.inventario.exception.StockInsuficienteException;
import com.aeroapex.inventario.repository.MovimientoInventarioRepository;
import com.aeroapex.inventario.repository.ProductoRepository;
import com.aeroapex.inventario.repository.VentaRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VentaServiceTest {

    private final VentaRepository ventas = mock(VentaRepository.class);
    private final ProductoRepository productos = mock(ProductoRepository.class);
    private final MovimientoInventarioRepository movimientos = mock(MovimientoInventarioRepository.class);
    private final VentaService servicio =
            new VentaService(ventas, productos, movimientos, DatosPrueba.RELOJ);

    private final Producto casco = DatosPrueba.producto(1L, "Casco", 180_000, 269_000, 5);
    private final Producto guantes = DatosPrueba.producto(2L, "Guantes", 38_000, 65_000, 10);

    @BeforeEach
    void prepararRepositorios() {
        when(productos.buscarParaActualizar(anyCollection())).thenReturn(List.of(casco, guantes));
        when(ventas.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    void calculaElTotalYDescuentaExistencias() {
        VentaResponse venta = servicio.registrar(solicitud(new Item(1L, 1), new Item(2L, 2)));

        assertThat(venta.total()).isEqualByComparingTo("399000");
        assertThat(venta.detalles()).hasSize(2);
        assertThat(casco.getExistencias()).isEqualTo(4);
        assertThat(guantes.getExistencias()).isEqualTo(8);
    }

    @Test
    void sumaLasCantidadesDeUnProductoRepetido() {
        VentaResponse venta = servicio.registrar(solicitud(new Item(2L, 1), new Item(2L, 3)));

        assertThat(venta.detalles()).hasSize(1);
        assertThat(venta.detalles().get(0).cantidad()).isEqualTo(4);
        assertThat(guantes.getExistencias()).isEqualTo(6);
    }

    @Test
    void permiteVenderLaUltimaUnidad() {
        servicio.registrar(solicitud(new Item(1L, 5)));

        assertThat(casco.getExistencias()).isZero();
    }

    @Test
    void rechazaLaVentaSinExistenciasSuficientes() {
        assertThatThrownBy(() -> servicio.registrar(solicitud(new Item(1L, 6))))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessageContaining("disponibles 5, solicitadas 6");

        assertThat(casco.getExistencias()).isEqualTo(5);
        verify(ventas, never()).save(any());
    }

    @Test
    void rechazaProductosInactivos() {
        casco.cambiarEstado(false, LocalDateTime.now(DatosPrueba.RELOJ));

        assertThatThrownBy(() -> servicio.registrar(solicitud(new Item(1L, 1))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("inactivo");
    }

    @Test
    void informaCuandoElProductoNoExiste() {
        assertThatThrownBy(() -> servicio.registrar(solicitud(new Item(99L, 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void usaConsumidorFinalCuandoNoHayCliente() {
        assertThat(servicio.registrar(solicitud(new Item(1L, 1))).cliente()).isEqualTo("Consumidor final");
    }

    private static RegistrarVentaRequest solicitud(Item... items) {
        return new RegistrarVentaRequest(" ", MetodoPago.EFECTIVO, List.of(items));
    }
}
