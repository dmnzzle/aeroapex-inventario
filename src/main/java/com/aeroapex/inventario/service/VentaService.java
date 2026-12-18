package com.aeroapex.inventario.service;

import com.aeroapex.inventario.dto.PaginaResponse;
import com.aeroapex.inventario.dto.RegistrarVentaRequest;
import com.aeroapex.inventario.dto.VentaResponse;
import com.aeroapex.inventario.dto.VentaResumenResponse;
import com.aeroapex.inventario.entity.MovimientoInventario;
import com.aeroapex.inventario.entity.Producto;
import com.aeroapex.inventario.entity.TipoMovimiento;
import com.aeroapex.inventario.entity.Venta;
import com.aeroapex.inventario.exception.RecursoNoEncontradoException;
import com.aeroapex.inventario.exception.ReglaNegocioException;
import com.aeroapex.inventario.repository.MovimientoInventarioRepository;
import com.aeroapex.inventario.repository.ProductoRepository;
import com.aeroapex.inventario.repository.VentaRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VentaService {

    static final String CLIENTE_POR_DEFECTO = "Consumidor final";
    private static final LocalDate PRIMERA_FECHA = LocalDate.of(2000, 1, 1);

    private final VentaRepository ventas;
    private final ProductoRepository productos;
    private final MovimientoInventarioRepository movimientos;
    private final Clock reloj;

    public VentaService(VentaRepository ventas, ProductoRepository productos,
                        MovimientoInventarioRepository movimientos, Clock reloj) {
        this.ventas = ventas;
        this.productos = productos;
        this.movimientos = movimientos;
        this.reloj = reloj;
    }

    /**
     * Registra la venta y descuenta las existencias en una sola transacción:
     * si un producto no tiene unidades suficientes, no se guarda ningún cambio.
     */
    @Transactional
    public VentaResponse registrar(RegistrarVentaRequest solicitud) {
        Map<Long, Integer> cantidades = agruparPorProducto(solicitud.items());
        Map<Long, Producto> encontrados = productos.buscarParaActualizar(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        Venta venta = new Venta(ahora, nombreCliente(solicitud.cliente()), solicitud.metodoPago());
        Map<Producto, Integer> existenciasPrevias = new LinkedHashMap<>();

        cantidades.forEach((id, cantidad) -> {
            Producto producto = encontrados.get(id);
            if (producto == null) {
                throw new RecursoNoEncontradoException("un producto", id);
            }
            if (!producto.isActivo()) {
                throw new ReglaNegocioException("El producto '" + producto.getNombre() + "' está inactivo");
            }
            existenciasPrevias.put(producto, producto.getExistencias());
            producto.descontar(cantidad, ahora);
            venta.agregarDetalle(producto, cantidad);
        });

        Venta guardada = ventas.save(venta);
        List<MovimientoInventario> salidas = new ArrayList<>();
        existenciasPrevias.forEach((producto, anterior) -> salidas.add(new MovimientoInventario(
                producto, TipoMovimiento.VENTA, anterior, "Venta No. " + guardada.getId(), ahora)));
        movimientos.saveAll(salidas);
        return VentaResponse.desde(guardada);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<VentaResumenResponse> consultar(LocalDate desde, LocalDate hasta, String cliente,
                                                          int pagina, int tamano) {
        Periodo periodo = new Periodo(
                desde != null ? desde : PRIMERA_FECHA,
                hasta != null ? hasta : LocalDate.now(reloj));
        PageRequest orden = PageRequest.of(pagina, tamano, Sort.by("fecha", "id").descending());
        return PaginaResponse.desde(ventas
                .findByFechaGreaterThanEqualAndFechaLessThanAndClienteContainingIgnoreCase(
                        periodo.inicio(), periodo.fin(), cliente == null ? "" : cliente.trim(), orden)
                .map(VentaResumenResponse::desde));
    }

    @Transactional(readOnly = true)
    public VentaResponse obtener(Long id) {
        return ventas.findWithDetallesById(id)
                .map(VentaResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("una venta", id));
    }

    /** Si un producto llega repetido en la solicitud, sus cantidades se suman en una sola línea. */
    private static Map<Long, Integer> agruparPorProducto(List<RegistrarVentaRequest.Item> items) {
        Map<Long, Integer> cantidades = new TreeMap<>();
        items.forEach(item -> cantidades.merge(item.productoId(), item.cantidad(), Math::addExact));
        return cantidades;
    }

    private static String nombreCliente(String cliente) {
        return cliente == null || cliente.isBlank() ? CLIENTE_POR_DEFECTO : cliente.trim();
    }
}
