package com.aeroapex.inventario.service;

import com.aeroapex.inventario.dto.ActualizarExistenciasRequest;
import com.aeroapex.inventario.dto.ActualizarPreciosRequest;
import com.aeroapex.inventario.dto.ActualizarProductoRequest;
import com.aeroapex.inventario.dto.CrearProductoRequest;
import com.aeroapex.inventario.dto.MovimientoResponse;
import com.aeroapex.inventario.dto.PaginaResponse;
import com.aeroapex.inventario.dto.ProductoResponse;
import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.entity.MovimientoInventario;
import com.aeroapex.inventario.entity.Producto;
import com.aeroapex.inventario.entity.TipoMovimiento;
import com.aeroapex.inventario.exception.RecursoNoEncontradoException;
import com.aeroapex.inventario.exception.ReglaNegocioException;
import com.aeroapex.inventario.exception.SolicitudInvalidaException;
import com.aeroapex.inventario.repository.MovimientoInventarioRepository;
import com.aeroapex.inventario.repository.ProductoRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final MovimientoInventarioRepository movimientos;
    private final Clock reloj;

    public ProductoService(ProductoRepository productos, MovimientoInventarioRepository movimientos, Clock reloj) {
        this.productos = productos;
        this.movimientos = movimientos;
        this.reloj = reloj;
    }

    @Transactional
    public ProductoResponse crear(CrearProductoRequest datos) {
        String sku = datos.sku().trim().toUpperCase(Locale.ROOT);
        if (productos.existsBySku(sku)) {
            throw new ReglaNegocioException("Ya existe un producto con el SKU " + sku);
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        Producto producto = new Producto(sku, datos.existencias(), ahora);
        producto.actualizarDatos(datos.nombre().trim(), datos.descripcion(), datos.marca(),
                datos.categoria(), datos.stockMinimo(), ahora);
        producto.actualizarPrecios(datos.precioCosto(), datos.precioVenta(), ahora);
        producto = productos.save(producto);
        if (producto.getExistencias() > 0) {
            movimientos.save(new MovimientoInventario(
                    producto, TipoMovimiento.ENTRADA, 0, "Inventario inicial", ahora));
        }
        return ProductoResponse.desde(producto);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ProductoResponse> consultar(String texto, Categoria categoria, boolean soloStockBajo,
                                                      boolean incluirInactivos, int pagina, int tamano) {
        PageRequest orden = PageRequest.of(pagina, tamano, Sort.by("nombre", "id"));
        return PaginaResponse.desde(productos
                .findAll(filtro(texto, categoria, soloStockBajo, incluirInactivos), orden)
                .map(ProductoResponse::desde));
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.desde(productos.findById(id).orElseThrow(() -> noExiste(id)));
    }

    @Transactional
    public ProductoResponse actualizarDatos(Long id, ActualizarProductoRequest datos) {
        Producto producto = bloquear(id);
        producto.actualizarDatos(datos.nombre().trim(), datos.descripcion(), datos.marca(),
                datos.categoria(), datos.stockMinimo(), LocalDateTime.now(reloj));
        return ProductoResponse.desde(producto);
    }

    @Transactional
    public ProductoResponse actualizarPrecios(Long id, ActualizarPreciosRequest datos) {
        Producto producto = bloquear(id);
        producto.actualizarPrecios(datos.precioCosto(), datos.precioVenta(), LocalDateTime.now(reloj));
        return ProductoResponse.desde(producto);
    }

    @Transactional
    public ProductoResponse actualizarExistencias(Long id, ActualizarExistenciasRequest datos) {
        if (datos.tipo() != TipoMovimiento.AJUSTE && datos.cantidad() == 0) {
            throw new SolicitudInvalidaException("La cantidad debe ser mayor que cero");
        }
        Producto producto = bloquear(id);
        int anterior = producto.getExistencias();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        switch (datos.tipo()) {
            case ENTRADA -> producto.ingresar(datos.cantidad(), ahora);
            case SALIDA -> producto.descontar(datos.cantidad(), ahora);
            case AJUSTE -> producto.ajustarExistencias(datos.cantidad(), ahora);
            case VENTA -> throw new SolicitudInvalidaException("Las ventas se registran en /api/ventas");
        }
        movimientos.save(new MovimientoInventario(producto, datos.tipo(), anterior, datos.motivo().trim(), ahora));
        return ProductoResponse.desde(producto);
    }

    /** No se borra el registro: las ventas anteriores siguen haciendo referencia a él. */
    @Transactional
    public ProductoResponse cambiarEstado(Long id, boolean activo) {
        Producto producto = bloquear(id);
        producto.cambiarEstado(activo, LocalDateTime.now(reloj));
        return ProductoResponse.desde(producto);
    }

    @Transactional(readOnly = true)
    public PaginaResponse<MovimientoResponse> consultarMovimientos(Long id, int pagina, int tamano) {
        if (!productos.existsById(id)) {
            throw noExiste(id);
        }
        PageRequest orden = PageRequest.of(pagina, tamano, Sort.by("id").descending());
        return PaginaResponse.desde(movimientos.findByProductoId(id, orden).map(MovimientoResponse::desde));
    }

    private Producto bloquear(Long id) {
        return productos.buscarParaActualizar(id).orElseThrow(() -> noExiste(id));
    }

    private static RecursoNoEncontradoException noExiste(Long id) {
        return new RecursoNoEncontradoException("un producto", id);
    }

    private static Specification<Producto> filtro(String texto, Categoria categoria,
                                                  boolean soloStockBajo, boolean incluirInactivos) {
        return (producto, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (texto != null && !texto.isBlank()) {
                String patron = "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(producto.<String>get("nombre")), patron),
                        cb.like(cb.lower(producto.<String>get("sku")), patron),
                        cb.like(cb.lower(producto.<String>get("marca")), patron)));
            }
            if (categoria != null) {
                condiciones.add(cb.equal(producto.get("categoria"), categoria));
            }
            if (soloStockBajo) {
                condiciones.add(cb.lessThanOrEqualTo(
                        producto.<Integer>get("existencias"), producto.<Integer>get("stockMinimo")));
            }
            if (!incluirInactivos) {
                condiciones.add(cb.isTrue(producto.<Boolean>get("activo")));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
