package com.aeroapex.inventario.entity;

import com.aeroapex.inventario.exception.StockInsuficienteException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 60)
    private String marca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Categoria categoria;

    @Column(name = "precio_costo", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioCosto;

    @Column(name = "precio_venta", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioVenta;

    @Column(nullable = false)
    private int existencias;

    @Column(name = "stock_minimo", nullable = false)
    private int stockMinimo;

    @Column(nullable = false)
    private boolean activo = true;

    /** Evita que dos ediciones simultáneas se sobrescriban entre sí. */
    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected Producto() {
        // Requerido por JPA
    }

    public Producto(String sku, int existenciasIniciales, LocalDateTime creadoEn) {
        this.sku = sku;
        this.existencias = existenciasIniciales;
        this.creadoEn = creadoEn;
        this.actualizadoEn = creadoEn;
    }

    public void actualizarDatos(String nombre, String descripcion, String marca,
                                Categoria categoria, int stockMinimo, LocalDateTime momento) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.marca = marca;
        this.categoria = categoria;
        this.stockMinimo = stockMinimo;
        this.actualizadoEn = momento;
    }

    public void actualizarPrecios(BigDecimal precioCosto, BigDecimal precioVenta, LocalDateTime momento) {
        this.precioCosto = precioCosto;
        this.precioVenta = precioVenta;
        this.actualizadoEn = momento;
    }

    public void ingresar(int cantidad, LocalDateTime momento) {
        this.existencias = Math.addExact(existencias, cantidad);
        this.actualizadoEn = momento;
    }

    public void descontar(int cantidad, LocalDateTime momento) {
        if (cantidad > existencias) {
            throw new StockInsuficienteException(nombre, existencias, cantidad);
        }
        this.existencias -= cantidad;
        this.actualizadoEn = momento;
    }

    public void ajustarExistencias(int cantidadContada, LocalDateTime momento) {
        this.existencias = cantidadContada;
        this.actualizadoEn = momento;
    }

    public void cambiarEstado(boolean activo, LocalDateTime momento) {
        this.activo = activo;
        this.actualizadoEn = momento;
    }

    public boolean tieneStockBajo() {
        return existencias <= stockMinimo;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getMarca() { return marca; }
    public Categoria getCategoria() { return categoria; }
    public BigDecimal getPrecioCosto() { return precioCosto; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public int getExistencias() { return existencias; }
    public int getStockMinimo() { return stockMinimo; }
    public boolean isActivo() { return activo; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
}
