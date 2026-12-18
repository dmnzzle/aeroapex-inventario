package com.aeroapex.inventario.repository;

import com.aeroapex.inventario.dto.ProductoVendidoResponse;
import com.aeroapex.inventario.dto.VentasPorDiaResponse;
import com.aeroapex.inventario.dto.VentasPorMetodoPagoResponse;
import com.aeroapex.inventario.entity.Venta;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** En todas las consultas por fecha, "desde" se incluye y "hasta" se excluye. */
public interface VentaRepository extends JpaRepository<Venta, Long> {

    @EntityGraph(attributePaths = {"detalles", "detalles.producto"})
    Optional<Venta> findWithDetallesById(Long id);

    Page<Venta> findByFechaGreaterThanEqualAndFechaLessThanAndClienteContainingIgnoreCase(
            LocalDateTime desde, LocalDateTime hasta, String cliente, Pageable pageable);

    List<Venta> findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaAscIdAsc(
            LocalDateTime desde, LocalDateTime hasta);

    @Query("""
            select new com.aeroapex.inventario.dto.VentasPorDiaResponse(
                       cast(v.fecha as LocalDate), count(v), sum(v.total))
            from Venta v
            where v.fecha >= :desde and v.fecha < :hasta
            group by cast(v.fecha as LocalDate)
            order by cast(v.fecha as LocalDate)
            """)
    List<VentasPorDiaResponse> totalesPorDia(
            @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
            select new com.aeroapex.inventario.dto.VentasPorMetodoPagoResponse(
                       v.metodoPago, count(v), sum(v.total))
            from Venta v
            where v.fecha >= :desde and v.fecha < :hasta
            group by v.metodoPago
            order by sum(v.total) desc
            """)
    List<VentasPorMetodoPagoResponse> totalesPorMetodoPago(
            @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    /** Devuelve vacío cuando no hubo ventas en el periodo. */
    @Query("""
            select sum(d.costoUnitario * d.cantidad)
            from DetalleVenta d join d.venta v
            where v.fecha >= :desde and v.fecha < :hasta
            """)
    Optional<BigDecimal> costoVendido(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
            select new com.aeroapex.inventario.dto.ProductoVendidoResponse(
                       p.id, p.sku, p.nombre, sum(d.cantidad), sum(d.subtotal))
            from DetalleVenta d join d.venta v join d.producto p
            where v.fecha >= :desde and v.fecha < :hasta
            group by p.id, p.sku, p.nombre
            order by sum(d.cantidad) desc, p.nombre
            """)
    List<ProductoVendidoResponse> productosMasVendidos(
            @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable pageable);
}
