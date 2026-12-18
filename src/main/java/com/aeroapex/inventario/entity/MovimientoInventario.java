package com.aeroapex.inventario.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Registro de cada cambio de existencias. No se edita ni se elimina. */
@Entity
@Table(name = "movimientos_inventario")
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimiento tipo;

    @Column(name = "existencia_anterior", nullable = false)
    private int existenciaAnterior;

    @Column(name = "existencia_nueva", nullable = false)
    private int existenciaNueva;

    @Column(nullable = false, length = 200)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    protected MovimientoInventario() {
        // Requerido por JPA
    }

    /** Debe crearse después de modificar el producto: toma de él las existencias nuevas. */
    public MovimientoInventario(Producto producto, TipoMovimiento tipo, int existenciaAnterior,
                                String motivo, LocalDateTime fecha) {
        this.producto = producto;
        this.tipo = tipo;
        this.existenciaAnterior = existenciaAnterior;
        this.existenciaNueva = producto.getExistencias();
        this.motivo = motivo;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public TipoMovimiento getTipo() { return tipo; }
    public int getExistenciaAnterior() { return existenciaAnterior; }
    public int getExistenciaNueva() { return existenciaNueva; }
    public String getMotivo() { return motivo; }
    public LocalDateTime getFecha() { return fecha; }
}
