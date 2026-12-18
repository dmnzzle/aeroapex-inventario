package com.aeroapex.inventario.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 120)
    private String cliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPago metodoPago;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<DetalleVenta> detalles = new ArrayList<>();

    protected Venta() {
        // Requerido por JPA
    }

    public Venta(LocalDateTime fecha, String cliente, MetodoPago metodoPago) {
        this.fecha = fecha;
        this.cliente = cliente;
        this.metodoPago = metodoPago;
    }

    /** Agrega una línea con los precios vigentes del producto y actualiza el total. */
    public void agregarDetalle(Producto producto, int cantidad) {
        DetalleVenta detalle = new DetalleVenta(this, producto, cantidad);
        detalles.add(detalle);
        total = total.add(detalle.getSubtotal());
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public String getCliente() { return cliente; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public BigDecimal getTotal() { return total; }
    public List<DetalleVenta> getDetalles() { return detalles; }
}
